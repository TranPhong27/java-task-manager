package com.system.monitor.ui.panels;

import com.system.monitor.service.StartupService;
import com.system.monitor.service.StartupService.StartupEntry;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class StartupPanel extends JPanel {

    private final StartupService svc = new StartupService();
    private final DefaultTableModel model;
    private final JTable table;

    private List<StartupEntry> entries;

    public StartupPanel() {
        setLayout(new BorderLayout(5, 5));

        model = new DefaultTableModel(
                new Object[]{"Name", "Command / Path", "Source", "Status"},
                0
        ) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        table = new JTable(model);
        table.setRowHeight(22);

        add(new JScrollPane(table), BorderLayout.CENTER);

        JButton btnRefresh = new JButton("Refresh");
        add(btnRefresh, BorderLayout.SOUTH);
        btnRefresh.addActionListener(e -> load());

        initContextMenu();

        load();
    }

    private void load() {
        entries = svc.getStartupEntries();
        model.setRowCount(0);

        for (StartupEntry e : entries) {
            model.addRow(new Object[]{
                    e.name,
                    e.command,
                    e.source,
                    e.enabled ? "Enabled" : "Disabled"
            });
        }
    }

    private void initContextMenu() {
        JPopupMenu menu = new JPopupMenu();

        JMenuItem miEnable = new JMenuItem("Enable");
        JMenuItem miDisable = new JMenuItem("Disable");

        menu.add(miEnable);
        menu.add(miDisable);

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger()) showMenu(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger()) showMenu(e);
            }

            private void showMenu(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row == -1) return;

                table.setRowSelectionInterval(row, row);
                StartupEntry entry = entries.get(row);

                miEnable.setEnabled(!entry.enabled);
                miDisable.setEnabled(entry.enabled);

                menu.show(table, e.getX(), e.getY());
            }
        });

        miDisable.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row == -1) return;

            StartupEntry entry = entries.get(row);
            if (svc.disable(entry)) {
                load();
            } else {
                showError();
            }
        });

        miEnable.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row == -1) return;

            StartupEntry entry = entries.get(row);
            if (svc.enable(entry)) {
                load();
            } else {
                showError();
            }
        });
    }

    private void showError() {
        JOptionPane.showMessageDialog(
                this,
                "Operation failed (may require administrator privileges)",
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}