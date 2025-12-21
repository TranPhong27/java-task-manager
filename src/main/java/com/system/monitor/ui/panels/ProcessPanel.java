package com.system.monitor.ui.panels;

import com.system.monitor.service.ProcessService;
import oshi.software.os.OSProcess;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class ProcessPanel extends JPanel {

    private final ProcessService ps = new ProcessService();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final JTable table;
    private final DefaultTableModel model;
    private final TableRowSorter<TableModel> sorter;

    private final JLabel searchLabel = new JLabel("Search:");
    private final JTextField searchField = new JTextField(20);
    private final JButton endTaskBtn = new JButton("End task");

    private Map<Integer, Double> cpuCache = new HashMap<>();
    private Set<Integer> topCpu = Set.of();
    private Set<Integer> topMem = Set.of();

    private static final Color LIGHT_BLUE = new Color(220, 235, 255);
    private static final Color DARK_BLUE = new Color(160, 190, 255);

    public ProcessPanel() {
        setLayout(new BorderLayout(5, 5));

        JPanel topBar = new JPanel();
        topBar.setLayout(new BoxLayout(topBar, BoxLayout.X_AXIS));

        searchField.setToolTipText("Search by name or PID");

        topBar.add(Box.createHorizontalGlue());
        topBar.add(searchLabel);
        topBar.add(Box.createHorizontalStrut(6));
        topBar.add(searchField);
        topBar.add(Box.createHorizontalStrut(12));
        topBar.add(endTaskBtn);

        add(topBar, BorderLayout.NORTH);

        endTaskBtn.setEnabled(false);

        model = new DefaultTableModel(
                new Object[] { "PID", "Name", "CPU", "Memory" },
                0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return switch (column) {
                    case 0 -> Integer.class;
                    case 2, 3 -> Double.class;
                    default -> String.class;
                };
            }
        };

        table = new JTable(model);
        table.setRowHeight(22);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);

        add(new JScrollPane(table), BorderLayout.CENTER);

        tuneColumns();
        applyRenderers();

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            void update() {
                String text = searchField.getText().trim();
                sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + text));
            }

            public void insertUpdate(DocumentEvent e) {
                update();
            }

            public void removeUpdate(DocumentEvent e) {
                update();
            }

            public void changedUpdate(DocumentEvent e) {
            }
        });

        table.getSelectionModel()
                .addListSelectionListener(e -> endTaskBtn.setEnabled(!table.getSelectionModel().isSelectionEmpty()));

        endTaskBtn.addActionListener(e -> endSelectedProcess());

        JPopupMenu menu = new JPopupMenu();
        JMenuItem endItem = new JMenuItem("End task");
        menu.add(endItem);
        endItem.addActionListener(e -> endSelectedProcess());

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.isPopupTrigger())
                    show(e);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.isPopupTrigger())
                    show(e);
            }

            private void show(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row != -1) {
                    table.setRowSelectionInterval(row, row);
                    menu.show(table, e.getX(), e.getY());
                }
            }
        });
        scheduler.scheduleAtFixedRate(this::refresh, 0, 1, TimeUnit.SECONDS);
    }

    private void refresh() {
        Integer selectedPid = null;
        int viewRow = table.getSelectedRow();
        if (viewRow != -1) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            selectedPid = (Integer) model.getValueAt(modelRow, 0);
        }

        List<OSProcess> processes = ps.getAllProcesses();

        Map<Integer, Double> newCpuCache = new HashMap<>();
        for (OSProcess p : processes) {
            if (p.getProcessID() == 0)
                continue;
            newCpuCache.put(p.getProcessID(), ps.getCpuPercent(p));
        }
        cpuCache = newCpuCache;

        topCpu = cpuCache.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(5)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        topMem = processes.stream()
                .filter(p -> p.getProcessID() != 0)
                .sorted((a, b) -> Long.compare(
                        b.getResidentSetSize(),
                        a.getResidentSetSize()))
                .limit(5)
                .map(OSProcess::getProcessID)
                .collect(Collectors.toSet());

        Integer finalSelectedPid = selectedPid;

        SwingUtilities.invokeLater(() -> {
            model.setRowCount(0);
            int rowToSelect = -1;

            for (OSProcess p : processes) {
                if (p.getProcessID() == 0)
                    continue;

                double cpu = cpuCache.getOrDefault(p.getProcessID(), 0.0);
                double memMB = p.getResidentSetSize() / 1024.0 / 1024.0;

                model.addRow(new Object[] {
                        p.getProcessID(),
                        p.getName(),
                        cpu,
                        memMB
                });

                if (finalSelectedPid != null &&
                        p.getProcessID() == finalSelectedPid) {
                    rowToSelect = model.getRowCount() - 1;
                }
            }

            if (rowToSelect != -1) {
                int viewIndex = table.convertRowIndexToView(rowToSelect);
                table.setRowSelectionInterval(viewIndex, viewIndex);
            }
        });
    }

    private void endSelectedProcess() {
        int viewRow = table.getSelectedRow();
        if (viewRow == -1)
            return;

        int modelRow = table.convertRowIndexToModel(viewRow);
        int pid = (Integer) model.getValueAt(modelRow, 0);

        if (!ps.killProcess(pid)) {
            JOptionPane.showMessageDialog(
                    this,
                    "Cannot end process",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void tuneColumns() {
        TableColumnModel cm = table.getColumnModel();
        cm.getColumn(0).setPreferredWidth(70);
        cm.getColumn(1).setPreferredWidth(220);
        cm.getColumn(2).setPreferredWidth(80);
        cm.getColumn(3).setPreferredWidth(90);

        for (int i = 0; i < cm.getColumnCount(); i++)
            cm.getColumn(i).setResizable(false);
    }

    private void applyRenderers() {
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(center);

        table.getColumnModel().getColumn(1).setCellRenderer(center);

        table.getColumnModel().getColumn(2)
                .setCellRenderer(new ResourceRenderer(true));

        table.getColumnModel().getColumn(3)
                .setCellRenderer(new ResourceRenderer(false));
    }

    private class ResourceRenderer extends DefaultTableCellRenderer {
        private final boolean cpu;

        ResourceRenderer(boolean cpu) {
            this.cpu = cpu;
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value,
                boolean isSelected, boolean hasFocus,
                int row, int column) {

            Component c = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);

            int modelRow = table.convertRowIndexToModel(row);
            int pid = (Integer) model.getValueAt(modelRow, 0);

            boolean isTop = cpu
                    ? topCpu.contains(pid)
                    : topMem.contains(pid);

            if (!isSelected) {
                c.setBackground(isTop ? DARK_BLUE : LIGHT_BLUE);
                c.setForeground(Color.BLACK);
            }

            if (value instanceof Double d) {
                setText(cpu
                        ? String.format("%.1f%%", d)
                        : String.format("%.1f MB", d));
            }

            return c;
        }
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}
