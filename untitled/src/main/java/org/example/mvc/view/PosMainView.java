package org.example.mvc.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import lombok.Getter;
import org.example.mvc.model.Article;
import org.example.mvc.model.Category;
import org.example.mvc.model.User;

@Getter
public class PosMainView extends JPanel {
    private static final int THUMB_SIZE = 44;
    private static final Path DRINK_IMAGES_DIR = Paths.get("data", "images", "drinks");

    private final JComboBox<String> categoryFilter = new JComboBox<>();
    private final DefaultTableModel drinksModel = new DefaultTableModel(
            new Object[]{"ID", "Pic", "Drink", "Category", "Price", "Stock", "Status"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return columnIndex == 1 ? ImageIcon.class : Object.class;
        }
    };
    private final JTable drinksTable = new JTable(drinksModel);

    private final DefaultTableModel ticketModel = new DefaultTableModel(
            new Object[]{"ID", "Item", "Qty", "Unit", "Subtotal"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable ticketTable = new JTable(ticketModel);

    private final JLabel totalLabel = new JLabel("Total: 0.00");
    private final JLabel loggedInUserLabel = new JLabel("Not signed in");
    private final JButton addToTicketButton = new JButton("Add to Ticket");
    private final JButton removeItemButton = new JButton("Remove");
    private final JButton completeSaleButton = new JButton("Complete Sale");
    private final JButton restockButton = new JButton("Restock");
    private final JButton manageMenuButton = new JButton("Manage Menu");
    private final JButton logoutButton = new JButton("Logout");
    private final JButton manageUsersButton = new JButton("Manage Users");

    private final Map<String, ImageIcon> iconCache = new HashMap<>();
    private final ImageIcon placeholderIcon = createPlaceholderIcon();

    public PosMainView() {
        setLayout(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        add(buildTopBar(), BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                buildCatalogPanel(),
                buildTicketPanel()
        );
        splitPane.setResizeWeight(0.58);
        splitPane.setDividerLocation(560);
        add(splitPane, BorderLayout.CENTER);
    }

    private JPanel buildTopBar() {
        JPanel top = new JPanel(new BorderLayout());
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        categoryFilter.addItem("All");
        filterPanel.add(new JLabel("Category:"));
        filterPanel.add(categoryFilter);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        loggedInUserLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        actionPanel.add(loggedInUserLabel);
        actionPanel.add(manageMenuButton);
        actionPanel.add(manageUsersButton);
        actionPanel.add(restockButton);
        actionPanel.add(logoutButton);

        top.add(filterPanel, BorderLayout.WEST);
        top.add(actionPanel, BorderLayout.EAST);
        return top;
    }

    private JPanel buildCatalogPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Drinks"));
        drinksTable.setRowHeight(52);
        drinksTable.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        drinksTable.setDefaultRenderer(Object.class, createStockHighlightRenderer());
        drinksTable.setDefaultRenderer(ImageIcon.class, createIconHighlightRenderer());
        drinksTable.getColumnModel().getColumn(1).setPreferredWidth(60);
        drinksTable.getColumnModel().getColumn(1).setMaxWidth(72);
        panel.add(new JScrollPane(drinksTable), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.add(addToTicketButton);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private DefaultTableCellRenderer createStockHighlightRenderer() {
        Color outBg = new Color(255, 214, 214);
        Color outFg = new Color(140, 20, 20);
        Color lowStockBg = new Color(255, 243, 199);
        Color lowStockFg = new Color(120, 72, 0);
        Color defaultBg = drinksTable.getBackground();
        Color defaultFg = drinksTable.getForeground();
        Color selectedBg = drinksTable.getSelectionBackground();
        Color selectedFg = drinksTable.getSelectionForeground();

        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean isSelected,
                    boolean hasFocus,
                    int row,
                    int column
            ) {
                Component cell = super.getTableCellRendererComponent(
                        table, value, isSelected, hasFocus, row, column
                );
                applyStockColors(cell, table, row, isSelected, defaultBg, defaultFg, selectedBg, selectedFg, outBg, outFg, lowStockBg, lowStockFg);
                return cell;
            }
        };
    }

    private DefaultTableCellRenderer createIconHighlightRenderer() {
        Color outBg = new Color(255, 214, 214);
        Color outFg = new Color(140, 20, 20);
        Color lowStockBg = new Color(255, 243, 199);
        Color lowStockFg = new Color(120, 72, 0);
        Color defaultBg = drinksTable.getBackground();
        Color defaultFg = drinksTable.getForeground();
        Color selectedBg = drinksTable.getSelectionBackground();
        Color selectedFg = drinksTable.getSelectionForeground();

        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table,
                    Object value,
                    boolean isSelected,
                    boolean hasFocus,
                    int row,
                    int column
            ) {
                JLabel label = (JLabel) super.getTableCellRendererComponent(
                        table, "", isSelected, hasFocus, row, column
                );
                label.setHorizontalAlignment(JLabel.CENTER);
                label.setIcon(value instanceof ImageIcon ? (ImageIcon) value : placeholderIcon);
                applyStockColors(label, table, row, isSelected, defaultBg, defaultFg, selectedBg, selectedFg, outBg, outFg, lowStockBg, lowStockFg);
                return label;
            }
        };
    }

    private void applyStockColors(
            Component cell,
            JTable table,
            int row,
            boolean isSelected,
            Color defaultBg,
            Color defaultFg,
            Color selectedBg,
            Color selectedFg,
            Color outBg,
            Color outFg,
            Color lowStockBg,
            Color lowStockFg
    ) {
        if (isSelected) {
            cell.setBackground(selectedBg);
            cell.setForeground(selectedFg);
            return;
        }
        int modelRow = table.convertRowIndexToModel(row);
        Object statusObj = table.getModel().getValueAt(modelRow, 6);
        String status = statusObj != null ? statusObj.toString() : "";

        if ("OUT".equals(status)) {
            cell.setBackground(outBg);
            cell.setForeground(outFg);
        } else if ("LOW STOCK".equals(status)) {
            cell.setBackground(lowStockBg);
            cell.setForeground(lowStockFg);
        } else {
            cell.setBackground(defaultBg);
            cell.setForeground(defaultFg);
        }
    }

    private ImageIcon resolveThumbnail(String imagePath) {
        if (imagePath == null || imagePath.isBlank()) {
            return placeholderIcon;
        }
        String key = imagePath.trim();
        if (iconCache.containsKey(key)) {
            return iconCache.get(key);
        }

        Path candidate = Paths.get(key);
        if (!candidate.isAbsolute() && !Files.exists(candidate)) {
            candidate = DRINK_IMAGES_DIR.resolve(key);
        }
        if (!Files.exists(candidate) || !Files.isRegularFile(candidate)) {
            iconCache.put(key, placeholderIcon);
            return placeholderIcon;
        }

        ImageIcon raw = new ImageIcon(candidate.toAbsolutePath().toString());
        if (raw.getIconWidth() <= 0 || raw.getIconHeight() <= 0) {
            iconCache.put(key, placeholderIcon);
            return placeholderIcon;
        }

        BufferedImage scaled = new BufferedImage(THUMB_SIZE, THUMB_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = scaled.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(raw.getImage(), 0, 0, THUMB_SIZE, THUMB_SIZE, null);
        g2.dispose();

        ImageIcon icon = new ImageIcon(scaled);
        iconCache.put(key, icon);
        return icon;
    }

    private ImageIcon createPlaceholderIcon() {
        BufferedImage img = new BufferedImage(THUMB_SIZE, THUMB_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setColor(new Color(235, 238, 242));
        g2.fillRect(0, 0, THUMB_SIZE, THUMB_SIZE);
        g2.setColor(new Color(170, 178, 188));
        g2.drawRect(0, 0, THUMB_SIZE - 1, THUMB_SIZE - 1);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        g2.setColor(new Color(110, 118, 128));
        g2.drawString("NO IMG", 6, 26);
        g2.dispose();
        return new ImageIcon(img);
    }

    private JPanel buildTicketPanel() {
        JPanel panel = new JPanel(new BorderLayout(4, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Current Order"));
        ticketTable.setRowHeight(24);
        ticketTable.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        panel.add(new JScrollPane(ticketTable), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(4, 4));
        totalLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        footer.add(totalLabel, BorderLayout.NORTH);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        completeSaleButton.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        buttons.add(removeItemButton);
        buttons.add(completeSaleButton);
        footer.add(buttons, BorderLayout.SOUTH);

        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    public void setCategories(List<Category> categories) {
        String selected = (String) categoryFilter.getSelectedItem();
        categoryFilter.removeAllItems();
        categoryFilter.addItem("All");
        for (Category category : categories) {
            categoryFilter.addItem(category.getName());
        }
        if (selected != null) {
            categoryFilter.setSelectedItem(selected);
        }
    }

    public void setArticles(List<Article> articles) {
        iconCache.clear();
        drinksModel.setRowCount(0);
        for (Article a : articles) {
            String status = a.getStockQty() <= 0
                    ? "OUT"
                    : (a.isLowStock() ? "LOW STOCK" : "OK");
            drinksModel.addRow(new Object[]{
                    a.getId(),
                    resolveThumbnail(a.getImagePath()),
                    a.getName(),
                    a.getCategory() != null ? a.getCategory().getName() : "",
                    String.format("%.2f", a.getPrice()),
                    a.getStockQty(),
                    status
            });
        }
    }

    public void applyRolePermissions(User user) {
        boolean canManageInventory = user != null && user.canManageInventory();
        boolean canManageUsers = user != null && user.canManageUsers();
        manageMenuButton.setVisible(canManageInventory);
        restockButton.setVisible(canManageInventory);
        manageUsersButton.setVisible(canManageUsers);

        if (user != null) {
            loggedInUserLabel.setText("User: " + user.getUsername() + " (" + user.getRole().name() + ")");
        } else {
            loggedInUserLabel.setText("Not signed in");
        }
    }

    public String getSelectedCategory() {
        Object item = categoryFilter.getSelectedItem();
        return item != null ? item.toString() : "All";
    }

    public Long getSelectedDrinkId() {
        int row = drinksTable.getSelectedRow();
        return row >= 0 ? (Long) drinksModel.getValueAt(row, 0) : null;
    }

    public Long getSelectedTicketItemId() {
        int row = ticketTable.getSelectedRow();
        return row >= 0 ? (Long) ticketModel.getValueAt(row, 0) : null;
    }

    public void setTotal(double total) {
        totalLabel.setText(String.format("Total: %.2f", total));
    }
}
