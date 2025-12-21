package com.system.monitor.ui.performance;

import oshi.hardware.NetworkIF;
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

public class EthernetMiniItem extends JPanel {

    private final NetworkIF nif;
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final TimeSeries sendSeries = new TimeSeries("Send");
    private final TimeSeries receiveSeries = new TimeSeries("Receive");
    private final JLabel infoLabel = new JLabel();

    private double currentMaxRate = 1;
    private long lastPeakTime = System.currentTimeMillis();
    private final long HOLD_TIME = 60000;

    private NumberAxis yAxis;

    private long prevRx = -1;
    private long prevTx = -1;
    private long prevTime = System.currentTimeMillis();

    public EthernetMiniItem(NetworkIF nif) {
        this.nif = nif;
        setLayout(new BorderLayout(4, 4));

        infoLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        infoLabel.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        add(infoLabel, BorderLayout.NORTH);

        ChartPanel cp = createChart();
        add(cp, BorderLayout.CENTER);

        scheduler.scheduleAtFixedRate(this::update, 0, 1, TimeUnit.SECONDS);
    }

    private ChartPanel createChart() {
        sendSeries.setMaximumItemCount(60);
        receiveSeries.setMaximumItemCount(60);

        TimeSeriesCollection ds = new TimeSeriesCollection();
        ds.addSeries(sendSeries);
        ds.addSeries(receiveSeries);

        JFreeChart chart = ChartFactory.createTimeSeriesChart(null, null, null, ds, false, false, false);
        chart.setBackgroundPaint(new Color(245, 245, 250));
        chart.setBorderVisible(true);
        chart.setBorderPaint(new Color(200, 200, 210));
        chart.setPadding(new RectangleInsets(4, 4, 4, 4));

        XYPlot plot = chart.getXYPlot();
        yAxis = (NumberAxis) plot.getRangeAxis();
        yAxis.setRange(0, currentMaxRate);
        yAxis.setTickLabelsVisible(false);
        yAxis.setTickMarksVisible(false);
        yAxis.setAxisLineVisible(false);

        plot.getDomainAxis().setTickLabelsVisible(false);
        plot.getDomainAxis().setTickMarksVisible(false);
        plot.getDomainAxis().setAxisLineVisible(false);

        plot.setRangeGridlinesVisible(false);
        plot.setBackgroundPaint(new Color(245, 245, 250));

        XYLineAndShapeRenderer r = new XYLineAndShapeRenderer();
        r.setSeriesPaint(0, new Color(16, 172, 132));
        r.setSeriesPaint(1, new Color(0, 120, 215));
        r.setSeriesStroke(0, new BasicStroke(2f));
        r.setSeriesStroke(1, new BasicStroke(2f));
        r.setDefaultShapesVisible(false);
        plot.setRenderer(r);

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

    private void updateScale(double peak) {
        double suggested = autoScale(peak);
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
        nif.updateAttributes();
        long rx = nif.getBytesRecv();
        long tx = nif.getBytesSent();
        long now = System.currentTimeMillis();

        if (prevRx < 0) {
            prevRx = rx;
            prevTx = tx;
            prevTime = now;
            return;
        }

        long dRx = rx - prevRx;
        long dTx = tx - prevTx;
        long dt = now - prevTime;
        prevRx = rx;
        prevTx = tx;
        prevTime = now;

        double recv = (dRx * 8.0) / (dt * 1000.0);
        double send = (dTx * 8.0) / (dt * 1000.0);
        double peak = Math.max(recv, send);

        updateScale(peak);

        SwingUtilities.invokeLater(() -> {
            yAxis.setRange(0, currentMaxRate);
            sendSeries.addOrUpdate(new Millisecond(), send);
            receiveSeries.addOrUpdate(new Millisecond(), recv);
            infoLabel.setText(String.format("S: %.1f R: %.1f Mbps", send, recv));
        });
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
