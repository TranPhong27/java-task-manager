package com.system.monitor.ui.panels;

import com.system.monitor.service.CpuService;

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

public class CpuPanel extends JPanel {

    private final CpuService cpuService = new CpuService();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final TimeSeries overallSeries = new TimeSeries("Overall CPU");
    private TimeSeries[] coreSeries;

    private CardLayout card = new CardLayout();
    private JPanel graphContainer = new JPanel(card);

    private boolean showingOverall = true;
    
    private final JLabel mainLabel = new JLabel();
    private final JLabel cpuNameLabel = new JLabel();
    private final JLabel utilLabel = new JLabel();
    private final JLabel socketsLabel = new JLabel();
    private final JLabel coresLabel = new JLabel();
    private final JLabel logicalLabel = new JLabel();
    private final JLabel virtLabel = new JLabel();
    private final JLabel processesLabel = new JLabel();
    private final JLabel threadsLabel = new JLabel();
    private final JLabel uptimeLabel = new JLabel();

    private JButton toggleBtn = new JButton("Change graph to → Logical processors"); 

    public CpuPanel() {
        setLayout(new BorderLayout(10, 10));

        JPanel top = new JPanel(new BorderLayout());
        mainLabel.setText("CPU");
        mainLabel.setFont(new Font("Segoe UI", Font.BOLD, 18));
        cpuNameLabel.setText(cpuService.getCpuName());
        cpuNameLabel.setFont(new Font("Segoe UI", Font.PLAIN, 15));

        top.add(mainLabel, BorderLayout.WEST);
        top.add(cpuNameLabel, BorderLayout.EAST);
        top.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        add(top, BorderLayout.NORTH);

        JPanel overallGraph = createOverallCpuChart();
        JPanel perCoreGraph = createPerCoreCharts();
        graphContainer.add(overallGraph, "overall");
        graphContainer.add(perCoreGraph, "cores");
        add(graphContainer, BorderLayout.CENTER);

        JPanel info = new JPanel(new GridLayout(0, 4, 10, 10));
        addRow(info, "Utilization:", utilLabel);
        addRow(info, "Sockets:", socketsLabel);
        addRow(info, "Processes:", processesLabel);
        addRow(info, "Cores:", coresLabel);
        addRow(info, "Threads:", threadsLabel);
        addRow(info, "Logical processors:", logicalLabel);
        addRow(info, "Up time:", uptimeLabel);
        addRow(info, "Virtualization:", virtLabel);
        info.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        toggleBtn.addActionListener(e -> toggleGraph());
        
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(toggleBtn, BorderLayout.NORTH);
        bottom.add(info, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        scheduler.scheduleAtFixedRate(this::update, 0, 1, TimeUnit.SECONDS);
    }
    
    private JPanel createOverallCpuChart() {
        overallSeries.setMaximumItemCount(60);
        TimeSeriesCollection dataset = new TimeSeriesCollection(overallSeries);

        JFreeChart chart = ChartFactory.createTimeSeriesChart("", null, null, dataset, false, false, false);
        styleChart(chart);

        XYPlot plot = chart.getXYPlot();
        stylePlot(plot);
        plot.getRangeAxis().setLabel("% Utilization");
        plot.getRangeAxis().setTickLabelsVisible(true);

        XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();
        renderer.setSeriesPaint(0, new Color(91, 143, 249));
        renderer.setSeriesStroke(0, new BasicStroke(2f));
        renderer.setDefaultShapesVisible(false);
        plot.setRenderer(renderer);

        ChartPanel panel = new ChartPanel(chart);
        panel.setPreferredSize(new Dimension(600, 260));
        panel.setMouseZoomable(false);
        return panel;
    }

    private JPanel createPerCoreCharts() {
        int cores = cpuService.getLogicalProcessors();
        coreSeries = new TimeSeries[cores];

        JPanel grid = new JPanel(new GridLayout(0, 4, 10, 10));
        for (int i = 0; i < cores; i++) {
            coreSeries[i] = new TimeSeries("Core " + i);
            coreSeries[i].setMaximumItemCount(60);
            TimeSeriesCollection ds = new TimeSeriesCollection(coreSeries[i]);
            JFreeChart chart = ChartFactory.createTimeSeriesChart("", null, null, ds, false, false, false);
            styleChart(chart);

            XYPlot plot = chart.getXYPlot();
            stylePlot(plot);

            XYLineAndShapeRenderer renderer = new XYLineAndShapeRenderer();
            renderer.setSeriesPaint(0, new Color(91, 143, 249));
            renderer.setSeriesStroke(0, new BasicStroke(2f));
            renderer.setDefaultShapesVisible(false);
            plot.setRenderer(renderer);

            ChartPanel cp = new ChartPanel(chart);
            cp.setPreferredSize(new Dimension(200, 120));
            cp.setMouseZoomable(false);
            grid.add(cp);
        }
        return grid;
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
        yAxis.setTickUnit(new NumberTickUnit(10));
        yAxis.setTickLabelsVisible(false);
        yAxis.setTickMarksVisible(false);
        yAxis.setAxisLineVisible(false);

        plot.getDomainAxis().setTickLabelsVisible(false);
        plot.getDomainAxis().setTickMarksVisible(false);
        plot.getDomainAxis().setAxisLineVisible(false);

        plot.setRangeGridlinesVisible(true);
        plot.setRangeGridlinePaint(Color.GRAY);
        plot.setBackgroundPaint(new Color(245, 245, 250));
    }

    private void toggleGraph() {
        if (showingOverall) {
            card.show(graphContainer, "cores");
            toggleBtn.setText("Change graph to → Overall utilization");
        } else {
            card.show(graphContainer, "overall");
            toggleBtn.setText("Change graph to → Logical processors");
        }
        showingOverall = !showingOverall;
    }

    private void addRow(JPanel p, String name, JLabel value) {
        p.add(new JLabel(name));
        p.add(value);
    }

    private String formatUptime(long sec) {
        long d = sec / 86400;
        long h = (sec % 86400) / 3600;
        long m = (sec % 3600) / 60;
        long s = sec % 60;
        if (d > 0) {
            return String.format("%d:%02d:%02d:%02d", d, h, m, s);
        } else {
            return String.format("%02d:%02d:%02d", h, m, s);
        }
    }

    private void update() {
        double overall = cpuService.getCpuLoadPercent();
        double[] perCore = cpuService.getPerCoreLoad();

        SwingUtilities.invokeLater(() -> {
            overallSeries.addOrUpdate(new Millisecond(), overall);
            for (int i = 0; i < perCore.length; i++) {
                coreSeries[i].addOrUpdate(new Millisecond(), perCore[i]);
            }
            utilLabel.setText(String.format("%.1f%%", overall));
            socketsLabel.setText(String.valueOf(cpuService.getSockets()));
            coresLabel.setText(String.valueOf(cpuService.getCores()));
            logicalLabel.setText(String.valueOf(cpuService.getLogicalProcessors()));
            virtLabel.setText(cpuService.isVirtualizationEnabled() ? "Enabled" : "Disabled");
            processesLabel.setText(String.valueOf(cpuService.getProcessCount()));
            threadsLabel.setText(String.valueOf(cpuService.getThreadCount()));
            uptimeLabel.setText(formatUptime(cpuService.getUptimeSeconds()));
        });
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}