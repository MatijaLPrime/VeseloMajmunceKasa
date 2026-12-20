package org.example.mvc.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.util.List;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import org.example.mvc.model.Article;
import org.example.mvc.model.PresekReport;
import org.example.mvc.model.PresekReport.ArticleRow;
import org.example.mvc.model.PresekReport.Filter;
import org.example.mvc.model.PresekReport.PeriodMode;
import org.example.mvc.model.PresekReport.WaiterRow;
import org.example.mvc.model.User;

public class PresekDialog extends JDialog {
    private static final Path EXPORT_DIR = Paths.get("data", "preseci");

    private static class ComboItem<T> {
        private final T value;
        private final String label;

        ComboItem(T value, String label) {
            this.value = value;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final Function<Filter, PresekReport> reportLoader;

    private final JComboBox<PeriodMode> periodCombo = new JComboBox<>(PeriodMode.values());
    private final JTextField periodValueField = new JTextField(11);
    private final JLabel periodHintLabel = new JLabel("(YYYY-MM-DD)");
    private final JComboBox<ComboItem<Long>> waiterCombo = new JComboBox<>();
    private final JComboBox<ComboItem<Long>> articleCombo = new JComboBox<>();
    private final JButton refreshButton = new JButton("Refresh");

    private final JLabel revenueLabel = new JLabel("Revenue: 0.00");
    private final JLabel receiptsLabel = new JLabel("Receipts: 0");
    private final JLabel itemsLabel = new JLabel("Items Sold: 0");

    private final DefaultTableModel articleModel = new DefaultTableModel(
            new Object[]{"Drink", "Qty Sold", "Receipts", "Revenue"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final DefaultTableModel waiterModel = new DefaultTableModel(
            new Object[]{"Waiter", "Receipts", "Revenue"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private PresekReport lastReport;

    public PresekDialog(
            JFrame owner,
            List<User> users,
            List<Article> articles,
            Function<Filter, PresekReport> reportLoader
    ) {
        super(owner, "Presek - Sales Review", true);
        this.reportLoader = reportLoader;

        setSize(820, 540);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(8, 8));

        waiterCombo.addItem(new ComboItem<>(null, "All Waiters"));
        for (User u : users) {
            waiterCombo.addItem(new ComboItem<>(u.getId(), u.getUsername() + " (" + u.getRole().name() + ")"));
        }

        articleCombo.addItem(new ComboItem<>(null, "All Articles"));
        for (Article a : articles) {
            articleCombo.addItem(new ComboItem<>(a.getId(), a.getName()));
        }

        add(buildTopSection(), BorderLayout.NORTH);
        add(buildTablesSection(), BorderLayout.CENTER);
        add(buildFooterSection(), BorderLayout.SOUTH);

        periodCombo.setSelectedItem(PeriodMode.DAILY);
        applyPeriodDefault();

        periodCombo.addActionListener(e -> {
            applyPeriodDefault();
            reloadReport();
        });
        waiterCombo.addActionListener(e -> reloadReport());
        articleCombo.addActionListener(e -> reloadReport());
        refreshButton.addActionListener(e -> reloadReport());

        reloadReport();
    }

    private JPanel buildTopSection() {
        JPanel container = new JPanel(new BorderLayout(6, 6));
        container.setBorder(BorderFactory.createEmptyBorder(8, 8, 0, 8));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        filters.setBorder(BorderFactory.createTitledBorder("Filters"));
        filters.add(new JLabel("Period:"));
        filters.add(periodCombo);
        filters.add(periodValueField);
        filters.add(periodHintLabel);
        filters.add(new JLabel("Waiter:"));
        filters.add(waiterCombo);
        filters.add(new JLabel("Article:"));
        filters.add(articleCombo);
        filters.add(refreshButton);

        JPanel summary = new JPanel(new GridLayout(1, 3, 10, 0));
        summary.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        Font kpiFont = new Font(Font.SANS_SERIF, Font.BOLD, 15);
        revenueLabel.setFont(kpiFont);
        receiptsLabel.setFont(kpiFont);
        itemsLabel.setFont(kpiFont);
        summary.add(revenueLabel);
        summary.add(receiptsLabel);
        summary.add(itemsLabel);

        container.add(filters, BorderLayout.NORTH);
        container.add(summary, BorderLayout.SOUTH);
        return container;
    }

    private JSplitPane buildTablesSection() {
        JTable articleTable = new JTable(articleModel);
        articleTable.setRowHeight(22);

        JTable waiterTable = new JTable(waiterModel);
        waiterTable.setRowHeight(22);

        JPanel left = new JPanel(new BorderLayout());
        left.setBorder(BorderFactory.createTitledBorder("By Drink"));
        left.add(new JScrollPane(articleTable), BorderLayout.CENTER);

        JPanel right = new JPanel(new BorderLayout());
        right.setBorder(BorderFactory.createTitledBorder("By Waiter"));
        right.add(new JScrollPane(waiterTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.6);
        split.setDividerLocation(470);
        return split;
    }

    private JPanel buildFooterSection() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        JButton copyButton = new JButton("Copy Text");
        JButton exportButton = new JButton("Export .txt");
        JButton closeButton = new JButton("Close");

        copyButton.addActionListener(e -> copyReportToClipboard());
        exportButton.addActionListener(e -> exportReportToFile());
        closeButton.addActionListener(e -> dispose());

        footer.add(copyButton);
        footer.add(exportButton);
        footer.add(closeButton);
        return footer;
    }

    private void applyPeriodDefault() {
        PeriodMode mode = (PeriodMode) periodCombo.getSelectedItem();
        if (mode == null) {
            return;
        }
        switch (mode) {
            case DAILY:
                periodValueField.setEnabled(true);
                periodValueField.setText(LocalDate.now().toString());
                periodHintLabel.setText("(YYYY-MM-DD)");
                break;
            case MONTHLY:
                periodValueField.setEnabled(true);
                periodValueField.setText(YearMonth.now().toString());
                periodHintLabel.setText("(YYYY-MM)");
                break;
            case YEARLY:
                periodValueField.setEnabled(true);
                periodValueField.setText(String.valueOf(Year.now().getValue()));
                periodHintLabel.setText("(YYYY)");
                break;
            case ALL_TIME:
            default:
                periodValueField.setEnabled(false);
                periodValueField.setText("");
                periodHintLabel.setText("(all records)");
                break;
        }
    }

    private void reloadReport() {
        PeriodMode mode = (PeriodMode) periodCombo.getSelectedItem();
        if (mode == null) {
            mode = PeriodMode.DAILY;
        }
        String periodVal = mode == PeriodMode.ALL_TIME ? null : periodValueField.getText().trim();

        ComboItem<Long> waiterItem = (ComboItem<Long>) waiterCombo.getSelectedItem();
        ComboItem<Long> articleItem = (ComboItem<Long>) articleCombo.getSelectedItem();

        Filter filter = new Filter(
                mode,
                periodVal,
                waiterItem != null ? waiterItem.value : null,
                articleItem != null ? articleItem.value : null
        );

        PresekReport report = reportLoader.apply(filter);
        this.lastReport = report;

        revenueLabel.setText(String.format("Revenue: %.2f", report.getTotalRevenue()));
        receiptsLabel.setText("Receipts: " + report.getReceiptCount());
        itemsLabel.setText("Items Sold: " + report.getItemsSold());

        articleModel.setRowCount(0);
        for (ArticleRow row : report.getByArticle()) {
            articleModel.addRow(new Object[]{
                    row.getArticleName(),
                    row.getQuantitySold(),
                    row.getReceiptCount(),
                    String.format("%.2f", row.getRevenue())
            });
        }

        waiterModel.setRowCount(0);
        for (WaiterRow row : report.getByWaiter()) {
            waiterModel.addRow(new Object[]{
                    row.getUsername(),
                    row.getReceiptCount(),
                    String.format("%.2f", row.getRevenue())
            });
        }
    }

    private String formatReportText() {
        if (lastReport == null) {
            return "";
        }
        Filter f = lastReport.getFilter();
        ComboItem<Long> waiterItem = (ComboItem<Long>) waiterCombo.getSelectedItem();
        ComboItem<Long> articleItem = (ComboItem<Long>) articleCombo.getSelectedItem();

        StringBuilder sb = new StringBuilder();
        sb.append("=== PRESEK ===\n");
        sb.append("Period:  ").append(f.getPeriodMode());
        if (f.getPeriodValue() != null && !f.getPeriodValue().isBlank()) {
            sb.append(" (").append(f.getPeriodValue()).append(")");
        }
        sb.append("\n");
        sb.append("Waiter:  ").append(waiterItem != null ? waiterItem.label : "All Waiters").append("\n");
        sb.append("Article: ").append(articleItem != null ? articleItem.label : "All Articles").append("\n");
        sb.append(String.format("Receipts: %d | Items Sold: %d | Revenue: %.2f%n",
                lastReport.getReceiptCount(), lastReport.getItemsSold(), lastReport.getTotalRevenue()));
        sb.append("\n-- By Drink --\n");
        for (ArticleRow r : lastReport.getByArticle()) {
            sb.append(String.format("%-26s %4d x   %8.2f%n", r.getArticleName(), r.getQuantitySold(), r.getRevenue()));
        }
        sb.append("\n-- By Waiter --\n");
        for (WaiterRow r : lastReport.getByWaiter()) {
            sb.append(String.format("%-20s %4d tix %8.2f%n", r.getUsername(), r.getReceiptCount(), r.getRevenue()));
        }
        return sb.toString();
    }

    private void copyReportToClipboard() {
        String text = formatReportText();
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
        JOptionPane.showMessageDialog(this, "Presek copied to clipboard.", "Copied", JOptionPane.INFORMATION_MESSAGE);
    }

    private void exportReportToFile() {
        try {
            Files.createDirectories(EXPORT_DIR);
            Filter f = lastReport != null ? lastReport.getFilter() : null;
            String tag = (f != null && f.getPeriodValue() != null && !f.getPeriodValue().isBlank())
                    ? f.getPeriodValue().replaceAll("[^a-zA-Z0-9_-]", "_")
                    : "all";
            Path out = EXPORT_DIR.resolve("presek-" + tag + "-" + System.currentTimeMillis() + ".txt");
            Files.writeString(out, formatReportText(), StandardCharsets.UTF_8);
            JOptionPane.showMessageDialog(this, "Saved to " + out.toString(), "Exported", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to export presek: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}