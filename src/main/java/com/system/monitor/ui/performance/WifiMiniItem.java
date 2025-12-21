package com.system.monitor.ui.performance;

import com.system.monitor.service.WifiService;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.data.time.Millisecond;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.*;

public class WifiMiniItem extends JPanel {

    private final WifiService wifiService = new WifiService();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final TimeSeries sendSeries = new TimeSeries("Send");
    private final TimeSeries receiveSeries = new TimeSeries("Receive");
    private final JLabel infoLabel = new JLabel();

    private double maxRateMbps = 1;
    private double currentMaxRate = 1;
    private long lastPeakTime = System.currentTimeMillis();
    private final long HOLD_TIME = 60000;

    private XYPlot rwPlot;
    private NumberAxis rwYAxis;

    public WifiMiniItem() {
        setLayout(new BorderLayout(4, 4));

        JPanel top = new JPanel(new BorderLayout());

        infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        infoLabel.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        top.add(infoLabel, BorderLayout.WEST);
        add(top, BorderLayout.NORTH);

        ChartPanel chartPanel = createMiniChart();
        add(chartPanel, BorderLayout.CENTER);

        scheduler.scheduleAtFixedRate(this::update, 0, 1, TimeUnit.SECONDS);
    }

    private ChartPanel createMiniChart() {
        sendSeries.setMaximumItemCount(60);
        receiveSeries.setMaximumItemCount(60);
        TimeSeriesCollection dataset = new TimeSeriesCollection();
        dataset.addSeries(sendSeries);
        dataset.addSeries(receiveSeries);

        JFreeChart chart = ChartFactory.createTimeSeriesChart(
                null, null, null,
                dataset,
                false, false, false);

        chart.setBackgroundPaint(new Color(245, 245, 250));
        chart.setBorderVisible(true);
        chart.setBorderPaint(new Color(200, 200, 210));
        chart.setPadding(new RectangleInsets(4, 4, 4, 4));

        rwPlot = chart.getXYPlot();
        rwYAxis = (NumberAxis) rwPlot.getRangeAxis();
        rwYAxis.setRange(0, maxRateMbps);
        rwYAxis.setTickLabelsVisible(false);
        rwYAxis.setTickMarksVisible(false);
        rwYAxis.setAxisLineVisible(false);

        rwPlot.getDomainAxis().setTickLabelsVisible(false);
        rwPlot.getDomainAxis().setTickMarksVisible(false);
        rwPlot.getDomainAxis().setAxisLineVisible(false);

        rwPlot.setRangeGridlinesVisible(false);
        rwPlot.setBackgroundPaint(new Color(245, 245, 250));

        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();
        renderer.setSeriesPaint(0, new Color(16, 172, 132));
        renderer.setSeriesPaint(1, new Color(0, 120, 215));
        renderer.setSeriesStroke(0, new BasicStroke(2f));
        renderer.setSeriesStroke(1, new BasicStroke(2f));
        renderer.setDefaultShapesVisible(false);
        rwPlot.setRenderer(renderer);

        ChartPanel panel = new ChartPanel(chart);
        panel.setPreferredSize(new Dimension(150, 55));
        panel.setMouseZoomable(false);

        return panel;
    }

    private double autoScale(double v) {
        if (v <= 1)
            return 1;
        if (v <= 5)
            return 5;
        if (v <= 10)
            return 10;
        if (v <= 50)
            return 50;
        if (v <= 100)
            return 100;
        if (v <= 500)
            return 500;
        return 1000;
    }

    private void updateScale(double peakMbps) {
        double suggested = autoScale(peakMbps);
        long now = System.currentTimeMillis();
        if (suggested > currentMaxRate) {
            currentMaxRate = suggested;
            lastPeakTime = now;
            return;
        }
        if (now - lastPeakTime >= HOLD_TIME) {
            currentMaxRate = suggested;
            lastPeakTime = now;
        }
    }

    private void update() {
        long[] speeds = wifiService.getSpeedBytesPerSec();
        long rx = speeds[0];
        long tx = speeds[1];

        double receive = rx * 8.0 / 1000000;
        double send = tx * 8.0 / 1000000;

        double peak = Math.max(receive, send);
        updateScale(peak);

        SwingUtilities.invokeLater(() -> {
            sendSeries.addOrUpdate(new Millisecond(), send);
            receiveSeries.addOrUpdate(new Millisecond(), receive);

            rwYAxis.setRange(0, currentMaxRate);

            infoLabel.setText(String.format("S: %.1f R: %.1f Mbps", send, receive));
        });
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}