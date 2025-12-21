package com.system.monitor.ui;

import com.system.monitor.service.EthernetService;
import com.system.monitor.ui.panels.*;
import com.system.monitor.ui.performance.CpuMiniItem;
import com.system.monitor.ui.performance.DiskMiniItem;
import com.system.monitor.ui.performance.MemoryMiniItem;
import com.system.monitor.ui.performance.PerformanceMainPanel;
import com.system.monitor.ui.performance.WifiMiniItem;
import com.system.monitor.ui.sidebar.SidebarPanel;

import oshi.hardware.NetworkIF;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

public class MainWindow extends JFrame {

    private CpuPanel cpuPanel = new CpuPanel();
    private final CpuMiniItem perfCpuMiniItem = new CpuMiniItem();
    private MemoryPanel memoryPanel = new MemoryPanel();
    private final MemoryMiniItem perfMemoryMiniItem = new MemoryMiniItem();
    private DiskPanel diskPanel = new DiskPanel();
    private final DiskMiniItem perfDiskMiniItem = new DiskMiniItem();
    private WifiPanel wifiPanel = new WifiPanel();
    private final WifiMiniItem perfWifiMiniItem = new WifiMiniItem();
    private List<EthernetPanel> ethPanels = new ArrayList<>();
    private ProcessPanel processPanel = new ProcessPanel();
    private StartupPanel startupPanel = new StartupPanel();

    private JPanel mainContent = new JPanel(new BorderLayout());
    private PerformanceMainPanel currentPerfPanel = null;

    public MainWindow() {

        setTitle("Java Task Manager");
        setSize(1200, 700);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setDividerLocation(180);
        split.setEnabled(false);
        split.setDividerSize(0);

        SidebarPanel sidebar = new SidebarPanel(item -> {
            if (item.equals("Performance")) {
                loadPerformancePanel();
            } else if (item.equals("Processes")) {
                mainContent.removeAll();
                mainContent.add(processPanel);
                mainContent.revalidate();
                mainContent.repaint();
            } else if (item.equals("Startup apps")) {
                mainContent.removeAll();
                mainContent.add(startupPanel);
                mainContent.revalidate();
                mainContent.repaint();
            } else {
                mainContent.removeAll();
                mainContent.add(new JLabel("Selected: " + item));
                mainContent.revalidate();
                mainContent.repaint();
            }
        });
        split.setLeftComponent(sidebar);
        split.setRightComponent(mainContent);

        sidebar.selectItem("Processes");
        mainContent.add(processPanel);

        add(split);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cpuPanel.shutdown();
                memoryPanel.shutdown();
                diskPanel.shutdown();
                wifiPanel.shutdown();
                perfCpuMiniItem.shutdown();
                perfMemoryMiniItem.shutdown();
                perfDiskMiniItem.shutdown();
                perfWifiMiniItem.shutdown();
                if (currentPerfPanel != null) currentPerfPanel.shutdownMinis();
                for (EthernetPanel ethPanel : ethPanels) {
                    ethPanel.shutdown();
                }
                processPanel.shutdown();
                super.windowClosing(e);
            }
        });
    }

    private void loadPerformancePanel() {
        ethPanels.clear();
        EthernetService ethService = new EthernetService();

        for (NetworkIF eth : ethService.getEthernetAdapters()) {
            ethPanels.add(new EthernetPanel(eth));
        }
        PerformanceMainPanel perf = new PerformanceMainPanel(cpuPanel, memoryPanel, diskPanel, wifiPanel, ethPanels, perfCpuMiniItem, perfMemoryMiniItem, perfDiskMiniItem, perfWifiMiniItem);

        currentPerfPanel = perf;
        mainContent.removeAll();
        mainContent.add(perf);
        mainContent.revalidate();
        mainContent.repaint();
    }
}