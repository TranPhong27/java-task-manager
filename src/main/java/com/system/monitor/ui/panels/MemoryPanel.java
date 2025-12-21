package com.system.monitor.ui.panels;

import com.system.monitor.service.MemoryService;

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

import java.awt.*;
import java.util.concurrent.*;
import javax.swing.*;

public class MemoryPanel extends JPanel {

    private final MemoryService mem = new MemoryService();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final TimeSeries memorySeries = new TimeSeries("Memory Usage");

    private final JLabel mainLabel = new JLabel();
    private final JLabel totalLabel = new JLabel();
    private final JLabel inUseLabel = new JLabel();
    private final JLabel availableLabel = new JLabel();
    private final JLabel committedLabel = new JLabel();
    private final JLabel cachedLabel = new JLabel();
    private final JLabel speedLabel = new JLabel();
    private final JLabel slotsLabel = new JLabel();
    private final JLabel reservedLabel = new JLabel();

    public MemoryPanel() {
        setLayout(new BorderLayout(10, 10));

        JPanel top = new JPanel(new BorderLayout());
        mainLabel.setText("Memory");
        mainLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        totalLabel.setText(toGB(mem.getTotal()));
        totalLabel.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        
        top.add(mainLabel, BorderLayout.WEST);
        top.add(totalLabel, BorderLayout.EAST);
        top.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        add(top, BorderLayout.NORTH);

        memorySeries.setMaximumItemCount(60);
        TimeSeriesCollection dataset = new TimeSeriesCollection(memorySeries);
        JFreeChart chart = ChartFactory.createTimeSeriesChart("", null, null, dataset, false, false, false);
        styleChart(chart);

        XYPlot plot = chart.getXYPlot();
        stylePlot(plot);

        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();
        renderer.setSeriesPaint(0, new Color(91, 143, 249));
        renderer.setSeriesStroke(0, new BasicStroke(2f));
        renderer.setDefaultShapesVisible(false);
        plot.setRenderer(renderer);

        ChartPanel panel = new ChartPanel(chart);
        panel.setPreferredSize(new Dimension(600, 260));
        panel.setMouseZoomable(false);
        add(panel, BorderLayout.CENTER);

        JPanel grid = new JPanel(new GridLayout(0, 4, 10, 10));
        addRow(grid, "In use:", inUseLabel);
        addRow(grid, "Speed:", speedLabel);
        addRow(grid, "Available:", availableLabel);
        addRow(grid, "Slots used:", slotsLabel);
        addRow(grid, "Committed:", committedLabel);
        addRow(grid, "Hardware reserved:", reservedLabel);
        addRow(grid, "Cached:", cachedLabel);
        grid.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(grid, BorderLayout.SOUTH);

        scheduler.scheduleAtFixedRate(this::update, 0, 1, TimeUnit.SECONDS);
    }

    private void styleChart(JFreeChart chart) {
        chart.setBackgroundPaint(new Color(245, 245, 250));
        chart.setBorderVisible(true);
        chart.setBorderPaint(new Color(200, 200, 210));
        chart.setPadding(new RectangleInsets(4, 4, 4, 4));
    }

    private void stylePlot(XYPlot plot) {
        NumberAxis yAxis = (NumberAxis) plot.getRangeAxis();
        yAxis.setRange(0, 100);
        yAxis.setLabel("% Memory usage");
        yAxis.setTickUnit(new NumberTickUnit(10));
        yAxis.setTickLabelsVisible(true);
        yAxis.setTickMarksVisible(false);
        yAxis.setAxisLineVisible(false);

        plot.getDomainAxis().setTickLabelsVisible(false);
        plot.getDomainAxis().setTickMarksVisible(false);
        plot.getDomainAxis().setAxisLineVisible(false);
        
        plot.setRangeGridlinePaint(Color.GRAY);
        plot.setRangeGridlinesVisible(true);
        plot.setBackgroundPaint(new Color(245, 245, 250));
    }

    private void addRow(JPanel panel, String name, JLabel value) {
        panel.add(new JLabel(name));
        panel.add(value);
    }

    private String toGB(long bytes) {
        return String.format("%.1f GB", bytes / 1024.0 / 1024.0 / 1024.0);
    }

    private void update() {
        double usedPercent = mem.getUsedPercent();

        SwingUtilities.invokeLater(() -> {
            memorySeries.addOrUpdate(new Millisecond(), usedPercent);

            inUseLabel.setText(toGB(mem.getUsed()));
            availableLabel.setText(toGB(mem.getAvailable()));
            committedLabel.setText(toGB(mem.getCommittedUsed()) + " / " + toGB(mem.getCommittedLimit()));
            cachedLabel.setText(toGB(mem.getCached()));
            speedLabel.setText(mem.getRamSpeedMHz() + " MT/s");
            slotsLabel.setText(mem.getSlotsUsed());
            reservedLabel.setText(mem.getHardwareReserved() / 1024 / 1024 + " MB");
        });
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}