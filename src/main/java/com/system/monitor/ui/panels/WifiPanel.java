package com.system.monitor.ui.panels;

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

import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.concurrent.*;
import javax.swing.*;

public class WifiPanel extends JPanel {

    private final WifiService net = new WifiService();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final TimeSeries sendSeries = new TimeSeries("Send");
    private final TimeSeries receiveSeries = new TimeSeries("Receive");

    private double maxRateMbps = 1;
    private double currentMaxRate = 1;
    private long lastPeakTime = System.currentTimeMillis();
    private final long HOLD_TIME = 60000;

    private XYPlot rwPlot;
    private NumberAxis rwYAxis;

    private final JLabel lblMain = new JLabel();
    private final JLabel lblDis = new JLabel();
    private final JLabel lblSend = new JLabel();
    private final JLabel lblRecv = new JLabel();
    private final JLabel lblAdapter = new JLabel();
    private final JLabel lblSsid = new JLabel();
    private final JLabel lblIPv4 = new JLabel();
    private final JLabel lblIPv6 = new JLabel();
    
    public WifiPanel() {
        setLayout(new BorderLayout(10, 10));

        JPanel top = new JPanel(new BorderLayout());
        lblMain.setText("Wi-Fi");
        lblMain.setFont(new Font("Segoe UI", Font.BOLD, 18));
        lblDis.setFont(new Font("Segoe UI", Font.PLAIN, 15));

        top.add(lblMain, BorderLayout.WEST);
        top.add(lblDis, BorderLayout.EAST);
        top.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        add(top, BorderLayout.NORTH);

        sendSeries.setMaximumItemCount(60);
        receiveSeries.setMaximumItemCount(60);
        JPanel srChart = createSRChart();
        add(srChart, BorderLayout.CENTER);

        JPanel grid = new JPanel(new GridLayout(0, 4, 10, 10));
        addRow(grid, "Send:", lblSend);
        addRow(grid, "SSID:", lblSsid);
        addRow(grid, "Receive:", lblRecv);
        addRow(grid, "IPv4 address:", lblIPv4);
        addRow(grid, "Adapter name:", lblAdapter);
        addRow(grid, "IPv6 address:", lblIPv6);
    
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

    private JPanel createSRChart() {
        TimeSeriesCollection dataset = new TimeSeriesCollection();
        dataset.addSeries(sendSeries);
        dataset.addSeries(receiveSeries);

        JFreeChart chart = ChartFactory.createTimeSeriesChart("Throughput", null, null, dataset, false, false,
                false);
        styleChart(chart);

        rwPlot = chart.getXYPlot();
        rwYAxis = (NumberAxis) rwPlot.getRangeAxis();
        rwYAxis.setLabel("Mbps");
        rwYAxis.setRange(0, maxRateMbps);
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
        r.setSeriesPaint(0, new Color(16, 172, 132));
        r.setSeriesPaint(1, new Color(0, 120, 215));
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
        p.add(makeLegendItem("Send", new Color(16, 172, 132)));
        p.add(makeLegendItem("Receive", new Color(0, 120, 215)));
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

    private String getCurrentSSID() {
        try {
            Process process = Runtime.getRuntime().exec("netsh wlan show interfaces");
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()));

            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.startsWith("SSID") && line.contains(":")) {
                    String[] parts = line.split(":", 2);
                    if (parts.length > 1) {
                        String ssid = parts[1].trim();
                        if (!ssid.isEmpty() && !ssid.equalsIgnoreCase("N/A")) {
                            return ssid;
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private void addRow(JPanel panel, String name, JLabel value) {
        panel.add(new JLabel(name));
        panel.add(value);
    }

    private String readable(long bytes) {
        double bits = bytes * 8.0;
        double kb = bits / 1000.0;
        if (kb < 1000)
            return String.format("%.1f Kbps", kb);
        double mb = kb / 1000.0;
        if (mb < 1000)
            return String.format("%.1f Mbps", mb);
        double gb = mb / 1000.0;
        return String.format("%.2f Gbps", gb);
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
        var nif = net.getPrimary();
        if (nif == null)
            return;

        nif.updateAttributes();
        long[] speed = net.getSpeedBytesPerSec();
        long rx = speed[0];
        long tx = speed[1];

        double receive = rx * 8.0 / 1000000;
        double send = tx * 8.0 / 1000000;
        double peak = Math.max(receive, send);
        updateScale(peak);

        SwingUtilities.invokeLater(() -> {
            sendSeries.addOrUpdate(new Millisecond(), send);
            receiveSeries.addOrUpdate(new Millisecond(), receive);
            rwYAxis.setRange(0, currentMaxRate);
            
            lblDis.setText(nif.getDisplayName());

            lblSend.setText(readable(tx));
            lblRecv.setText(readable(rx));
            lblAdapter.setText(nif.getIfAlias());
            lblSsid.setText(getCurrentSSID());
            lblIPv4.setText(nif.getIPv4addr()[0]);
            lblIPv6.setText(nif.getIPv6addr()[0]);
        });
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}