package com.system.monitor.ui.performance;

import com.system.monitor.ui.panels.*;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

public class PerformanceMainPanel extends JPanel {
    private CardLayout card = new CardLayout();
    private JPanel rightPanel = new JPanel(card);

    private CpuPanel cpuPanel;
    private MemoryPanel memoryPanel;
    private DiskPanel diskPanel;
    private WifiPanel wifiPanel;
    private List<EthernetPanel> ethPanels;
    private List<EthernetMiniItem> ethMinis = new ArrayList<>();

    public PerformanceMainPanel(CpuPanel cpuPanel, MemoryPanel memoryPanel, DiskPanel diskPanel, WifiPanel wifiPanel,
            List<EthernetPanel> ethPanels, CpuMiniItem cpuMiniItem, MemoryMiniItem memoryMiniItem,
            DiskMiniItem diskMiniItem, WifiMiniItem wifiMiniItem) {
        this.cpuPanel = cpuPanel;
        this.memoryPanel = memoryPanel;
        this.diskPanel = diskPanel;
        this.wifiPanel = wifiPanel;
        this.ethPanels = ethPanels;

        setLayout(new BorderLayout());

        PerformanceLeftPanel left = new PerformanceLeftPanel(this::showPanel, cpuMiniItem, memoryMiniItem, diskMiniItem,
                wifiMiniItem);

        rightPanel.add(cpuPanel, "CPU");
        rightPanel.add(memoryPanel, "Memory");
        rightPanel.add(diskPanel, "Disk");
        rightPanel.add(wifiPanel, "Wi-Fi");

        int i = 1;
        for (EthernetPanel ep : ethPanels) {
            String name = "Ethernet " + i;
            EthernetMiniItem mini = new EthernetMiniItem(ep.getNetworkIF());
            ethMinis.add(mini);
            left.addItemDynamic(name, this::showPanel, mini);
            rightPanel.add(ep, name);
            i++;
        }

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, rightPanel);
        split.setDividerLocation(260);
        split.setEnabled(false);
        add(split);
    }

    private void showPanel(String name) {
        card.show(rightPanel, name);
    }

    public void shutdownMinis() {
        for (EthernetMiniItem m : ethMinis) {
            try {
                m.shutdown();
            } catch (Exception ignored) {
            }
        }
    }
}