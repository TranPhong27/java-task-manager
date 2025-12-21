package com.system.monitor.ui.performance;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.HashMap;

public class PerformanceLeftPanel extends JPanel {

    public interface PerfListener {
        void onSelect(String name);
    }

    private JPanel selectedPanel = null;
    private HashMap<String, JPanel> items = new HashMap<>();
    private CpuMiniItem cpuMiniItem;
    private MemoryMiniItem memoryMiniItem;
    private DiskMiniItem diskMiniItem;
    private WifiMiniItem wifiMiniItem;

    public PerformanceLeftPanel(PerfListener listener, CpuMiniItem cpuMiniItem, MemoryMiniItem memoryMiniItem, DiskMiniItem diskMiniItem, WifiMiniItem wifiMiniItem) {
        this.cpuMiniItem = cpuMiniItem;
        this.memoryMiniItem = memoryMiniItem;
        this.diskMiniItem = diskMiniItem;
        this.wifiMiniItem = wifiMiniItem;
        setLayout(new GridLayout(0, 1, 0, 8));
        setBackground(new Color(245, 245, 250));

        addItem("CPU", listener);
        addItem("Memory", listener);
        addItem("Disk", listener);
        addItem("Wi-Fi", listener);

        selectItem("CPU");
    }

    public void addItemDynamic(String name, PerfListener listener, JComponent mini) {
        addItem(name, listener, mini);
        revalidate();
        repaint();
    }

    private void addItem(String name, PerfListener listener, JComponent mini) {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setBackground(new Color(245, 245, 250));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JLabel label = new JLabel(name);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        label.setPreferredSize(new Dimension(120, label.getPreferredSize().height));
        panel.add(label, BorderLayout.WEST);

        panel.add(mini, BorderLayout.EAST);
        
        items.put(name, panel);

        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selectItem(name);
                listener.onSelect(name);
            }

            @Override
            public void mouseEntered(MouseEvent e) {
                if (panel != selectedPanel)
                    panel.setBackground(new Color(230, 230, 240));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (panel != selectedPanel)
                    panel.setBackground(new Color(245, 245, 250));
            }
        });
        add(panel);
    }

    private void addItem(String name, PerfListener listener) {
        JPanel panel = new JPanel(new BorderLayout(8, 0));
        panel.setBackground(new Color(245, 245, 250));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));

        JLabel label = new JLabel(name);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        label.setPreferredSize(new Dimension(120, label.getPreferredSize().height));
        panel.add(label, BorderLayout.WEST);

        if (name.equals("CPU")) {
            panel.add(cpuMiniItem, BorderLayout.EAST);
        } else if (name.equals("Memory")){
            panel.add(memoryMiniItem, BorderLayout.EAST);
        } else if (name.equals("Disk")){
            panel.add(diskMiniItem, BorderLayout.EAST);
        } else if (name.equals("Wi-Fi")) {
            if (wifiMiniItem != null)
                panel.add(wifiMiniItem, BorderLayout.EAST);
            else
                panel.add(new JLabel(""), BorderLayout.EAST);
        } else {
            panel.add(new JLabel(""), BorderLayout.EAST);
        }

        items.put(name, panel);

        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selectItem(name);
                listener.onSelect(name);
            }
            @Override
            public void mouseEntered(MouseEvent e) {
                if (panel != selectedPanel)
                    panel.setBackground(new Color(230, 230, 240));
            }
            @Override
            public void mouseExited(MouseEvent e) {
                if (panel != selectedPanel)
                    panel.setBackground(new Color(245, 245, 250));
            }
        });
        add(panel);
    }

    public void selectItem(String name) {
        JPanel panel = items.get(name);
        if (panel == null)
            return;

        if (selectedPanel != null) {
            selectedPanel.setBackground(new Color(245, 245, 250));
        }
        selectedPanel = panel;
        selectedPanel.setBackground(new Color(210, 210, 235));
    }
}