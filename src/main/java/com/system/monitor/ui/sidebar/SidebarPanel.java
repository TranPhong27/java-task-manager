package com.system.monitor.ui.sidebar;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.HashMap;

public class SidebarPanel extends JPanel {

    public interface SidebarListener {
        void onSelect(String item);
    }

    private JPanel selectedPanel = null;
    private HashMap<String, JPanel> items = new HashMap<>();

    public SidebarPanel(SidebarListener listener) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(new Color(245, 245, 250));

        addItem("Processes", listener);
        addItem("Performance", listener);
        addItem("App history", listener);
        addItem("Startup apps", listener);
        addItem("Users", listener);
        addItem("Details", listener);
        addItem("Services", listener);
    }

    private void addItem(String name, SidebarListener listener) {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 8));
        panel.setPreferredSize(new Dimension(180, 32));
        panel.setMaximumSize(new Dimension(180, 32));
        panel.setMinimumSize(new Dimension(180, 32));
        panel.setBackground(new Color(245, 245, 250));

        JLabel label = new JLabel(name);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        panel.add(label);

        items.put(name, panel);

        panel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                selectItem(name);
                listener.onSelect(name);
            }
            @Override
            public void mouseEntered(MouseEvent e) {
                if (panel != selectedPanel) {
                    panel.setBackground(new Color(230, 230, 240));
                }
            }
            @Override
            public void mouseExited(MouseEvent e) {
                if (panel != selectedPanel) {
                    panel.setBackground(new Color(245, 245, 250));
                }
            }
        });
        add(panel);
        add(Box.createVerticalStrut(4)); 
    }

    public void selectItem(String name) {
        JPanel p = items.get(name);
        if (p == null)
            return;

        if (selectedPanel != null) {
            selectedPanel.setBackground(new Color(245, 245, 250));
        }
        selectedPanel = p;
        selectedPanel.setBackground(new Color(210, 210, 235));
    }
}