package com.system.monitor.ui.performance;

import com.system.monitor.service.DiskService;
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

public class DiskMiniItem extends JPanel {

    private final DiskService diskService = new DiskService();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private final TimeSeries series = new TimeSeries("Disk Active");
    private final JLabel percentLabel = new JLabel();

    public DiskMiniItem() {
        setLayout(new BorderLayout(4, 4));

        JPanel top = new JPanel(new BorderLayout());

        percentLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        percentLabel.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 0));
        top.add(percentLabel, BorderLayout.WEST);
        add(top, BorderLayout.NORTH);

        ChartPanel chartPanel = createMiniChart();
        add(chartPanel, BorderLayout.CENTER);

        scheduler.scheduleAtFixedRate(this::update, 0, 1, TimeUnit.SECONDS);
    }

    private ChartPanel createMiniChart() {
        series.setMaximumItemCount(60);

        TimeSeriesCollection dataset = new TimeSeriesCollection(series);

        JFreeChart chart = ChartFactory.createTimeSeriesChart(
                null, null, null,
                dataset,
                false, false, false);

        chart.setBackgroundPaint(new Color(245, 245, 250));
        chart.setBorderVisible(true);
        chart.setBorderPaint(new Color(200, 200, 210));
        chart.setPadding(new RectangleInsets(4, 4, 4, 4));

        XYPlot plot = chart.getXYPlot();
        NumberAxis yAxis = (NumberAxis) plot.getRangeAxis();
        yAxis.setRange(0, 100);
        yAxis.setTickLabelsVisible(false);
        yAxis.setTickMarksVisible(false);
        yAxis.setAxisLineVisible(false);

        plot.getDomainAxis().setTickLabelsVisible(false);
        plot.getDomainAxis().setTickMarksVisible(false);
        plot.getDomainAxis().setAxisLineVisible(false);

        plot.setRangeGridlinesVisible(false);
        plot.setBackgroundPaint(new Color(245, 245, 250));

        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();
        renderer.setSeriesPaint(0, new Color(91, 200, 123));
        renderer.setSeriesStroke(0, new BasicStroke(2f));
        renderer.setDefaultShapesVisible(false);
        plot.setRenderer(renderer);

        ChartPanel panel = new ChartPanel(chart);
        panel.setPreferredSize(new Dimension(150, 55));
        panel.setMouseZoomable(false);

        return panel;
    }

    private void update() {
        int active = diskService.getActiveTime();
        
        SwingUtilities.invokeLater(() -> {
            series.addOrUpdate(new Millisecond(), active);
            percentLabel.setText(String.format("%d%%", active));
        });
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
