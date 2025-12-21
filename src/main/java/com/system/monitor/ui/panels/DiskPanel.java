package com.system.monitor.ui.panels;

import com.system.monitor.service.DiskService;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.NumberTickUnit;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.ui.RectangleInsets;
import org.jfree.data.time.Millisecond;
import org.jfree.data.time.TimeSeries;
import org.jfree.data.time.TimeSeriesCollection;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.*;

public class DiskPanel extends JPanel {

    private final DiskService disk = new DiskService();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final TimeSeries activeSeries = new TimeSeries("Active");
    private final TimeSeries readSeries = new TimeSeries("Read");
    private final TimeSeries writeSeries = new TimeSeries("Write");

    private double maxRateMB = 1;
    private double currentMaxRate = 1;
    private long lastPeakTime = System.currentTimeMillis();
    private final long HOLD_TIME = 60000;

    private XYPlot rwPlot;
    private NumberAxis rwYAxis;

    private final JLabel mainLabel = new JLabel();
    private final JLabel typeLabel = new JLabel();
    private final JLabel activeLabel = new JLabel();
    private final JLabel responseLabel = new JLabel();
    private final JLabel readLabel = new JLabel();
    private final JLabel writeLabel = new JLabel();
    private final JLabel capacityLabel = new JLabel();
    private final JLabel formattedLabel = new JLabel();
    private final JLabel systemLabel = new JLabel();
    private final JLabel pageLabel = new JLabel();

    public DiskPanel() {
        setLayout(new BorderLayout(10, 10));

        JPanel top = new JPanel(new BorderLayout());
        mainLabel.setText("Disk");
        mainLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        typeLabel.setText(disk.getDiskType());
        typeLabel.setFont(new Font("Segoe UI", Font.PLAIN, 15));

        top.add(mainLabel, BorderLayout.WEST);
        top.add(typeLabel, BorderLayout.EAST);
        top.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        add(top, BorderLayout.NORTH);

        activeSeries.setMaximumItemCount(60);
        readSeries.setMaximumItemCount(60);
        writeSeries.setMaximumItemCount(60);

        ChartPanel activeChart = createActiveChart();
        JPanel rwChart = createRWChart();

        JPanel chartPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        chartPanel.add(activeChart);
        chartPanel.add(rwChart);
        add(chartPanel, BorderLayout.CENTER);

        JPanel grid = new JPanel(new GridLayout(0, 4, 10, 10));

        addRow(grid, "Active time:", activeLabel);
        addRow(grid, "Capacity:", capacityLabel);
        addRow(grid, "Average response time:", responseLabel);
        addRow(grid, "Formatted:", formattedLabel);
        addRow(grid, "Read speed:", readLabel);
        addRow(grid, "System disk:", systemLabel);
        addRow(grid, "Write speed:", writeLabel);
        addRow(grid, "Page file:", pageLabel);

        grid.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(grid, BorderLayout.SOUTH);

        capacityLabel.setText(toGB(disk.getCapacityBytes()));
        formattedLabel.setText(toGB(disk.getFormattedBytes()));
        systemLabel.setText(disk.isSystemDisk() ? "Yes" : "No");
        pageLabel.setText(disk.isPageFileHere() ? "Yes" : "No");

        scheduler.scheduleAtFixedRate(this::update, 0, 1, TimeUnit.SECONDS);
    }

    private ChartPanel createActiveChart() {
        TimeSeriesCollection dataset = new TimeSeriesCollection(activeSeries);
        JFreeChart chart = ChartFactory.createTimeSeriesChart("", null, null, dataset, false, false, false);
        styleChart(chart);

        XYPlot plot = chart.getXYPlot();
        stylePlotPercent(plot);

        XYLineAndShapeRenderer r = new XYLineAndShapeRenderer();
        r.setSeriesPaint(0, new Color(91, 200, 123));
        r.setSeriesStroke(0, new BasicStroke(2f));
        r.setDefaultShapesVisible(false);
        plot.setRenderer(r);

        ChartPanel panel = new ChartPanel(chart);
        panel.setPreferredSize(new Dimension(500, 160));
        panel.setMouseZoomable(false);
        return panel;
    }

    private void styleChart(JFreeChart chart) {
        chart.setBackgroundPaint(new Color(245, 245, 250));
        chart.setBorderVisible(true);
        chart.setBorderPaint(new Color(200, 200, 210));
        chart.setPadding(new RectangleInsets(4, 4, 4, 4));
    }

    private void stylePlotPercent(XYPlot plot) {
        NumberAxis y = (NumberAxis) plot.getRangeAxis();
        y.setRange(0, 100);
        y.setLabel("% Active time");
        y.setTickUnit(new NumberTickUnit(10));
        y.setTickLabelsVisible(true);
        y.setTickMarksVisible(false);
        y.setAxisLineVisible(false);

        plot.getDomainAxis().setTickLabelsVisible(false);
        plot.getDomainAxis().setTickMarksVisible(false);
        plot.getDomainAxis().setAxisLineVisible(false);

        plot.setRangeGridlinePaint(Color.GRAY);
        plot.setRangeGridlinesVisible(true);
        plot.setBackgroundPaint(new Color(245, 245, 250));
    }

    private JPanel createRWChart() {
        TimeSeriesCollection dataset = new TimeSeriesCollection();
        dataset.addSeries(readSeries);
        dataset.addSeries(writeSeries);

        JFreeChart chart = ChartFactory.createTimeSeriesChart("Disk transfer rate", null, null, dataset, false, false,
                false);
        styleChart(chart);

        rwPlot = chart.getXYPlot();
        rwYAxis = (NumberAxis) rwPlot.getRangeAxis();
        rwYAxis.setLabel("MB/s");
        rwYAxis.setRange(0, maxRateMB);
        rwYAxis.setTickLabelsVisible(true);
        rwYAxis.setTickMarksVisible(false);
        rwYAxis.setAxisLineVisible(false);

        rwPlot.getDomainAxis().setTickLabelsVisible(false);
        rwPlot.getDomainAxis().setTickMarksVisible(false);
        rwPlot.getDomainAxis().setAxisLineVisible(false);

        rwPlot.setRangeGridlinesVisible(true);
        rwPlot.setRangeGridlinePaint(Color.GRAY);
        rwPlot.setBackgroundPaint(new Color(245, 245, 250));

        XYLineAndShapeRenderer r = new XYLineAndShapeRenderer();
        r.setSeriesPaint(0, new Color(0, 170, 0));
        r.setSeriesPaint(1, new Color(200, 80, 220));
        r.setSeriesStroke(0, new BasicStroke(2f));
        r.setSeriesStroke(1, new BasicStroke(2f));
        r.setDefaultShapesVisible(false);
        rwPlot.setRenderer(r);

        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(500, 160));
        chartPanel.setMouseZoomable(false);

        JPanel container = new JPanel(new BorderLayout());
        container.add(chartPanel, BorderLayout.CENTER);
        container.add(simpleLegend(), BorderLayout.SOUTH);
        return container;
    }

    private JPanel simpleLegend() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        p.add(makeLegendItem("Read", new Color(0, 170, 0)));
        p.add(makeLegendItem("Write", new Color(200, 80, 220)));
        return p;
    }

    private JPanel makeLegendItem(String text, Color color) {
        JLabel box = new JLabel(" ");
        box.setOpaque(true);
        box.setBackground(color);
        box.setPreferredSize(new Dimension(12, 12));
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        item.add(box);
        item.add(new JLabel(text));
        return item;
    }

    private double autoScale(double v) {
        if(v <= 1)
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

    private void updateScale(double peakMB) {
        double suggested = autoScale(peakMB);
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

    private void addRow(JPanel panel, String name, JLabel value) {
        panel.add(new JLabel(name));
        panel.add(value);
    }

    private String toGB(long bytes) {
        return String.format("%d GB", bytes / 1024 / 1024 / 1024);
    }

    private String formatSpeed(double bytes) {
        double kb = bytes / 1024;
        if (kb < 1024)
            return String.format("%.1f KB/s", kb);
        double mb = kb / 1024;
        if (mb < 1024)
            return String.format("%.1f MB/s", mb);
        double gb = mb / 1024;
        return String.format("%.2f GB/s", gb);
    }

    private void update() {
        int active = disk.getActiveTime();
        double res = disk.getResponseTimeMs();
        double read = disk.getReadSpeedBytes();
        double write = disk.getWriteSpeedBytes();

        double readMB = read / 1024 / 1024;
        double writeMB = write / 1024 / 1024;
        double peak = Math.max(readMB, writeMB);
        updateScale(peak);

        SwingUtilities.invokeLater(() -> {
            activeSeries.addOrUpdate(new Millisecond(), active);
            readSeries.addOrUpdate(new Millisecond(), readMB);
            writeSeries.addOrUpdate(new Millisecond(), writeMB);
            
            rwYAxis.setRange(0, currentMaxRate);

            activeLabel.setText(active + "%");
            responseLabel.setText(String.format("%.1f ms", res));
            readLabel.setText(formatSpeed(read));
            writeLabel.setText(formatSpeed(write));
        });
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}