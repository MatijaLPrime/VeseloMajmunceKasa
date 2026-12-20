package org.example.mvc.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import lombok.Getter;
import org.example.mvc.model.Article;
import org.example.mvc.model.Category;
import org.example.mvc.model.Role;
import org.example.mvc.model.User;

@Getter
public class PosMainView extends JPanel {
    private static final int THUMB_SIZE = 44;
    private static final int CARD_IMAGE_SIZE = 124;
    private static final int CARD_MIN_WIDTH = 165;
    private static final int COL_ID = 0;
    private static final int COL_PIC = 1;
    private static final int COL_DRINK = 2;
    private static final int COL_CATEGORY = 3;
    private static final int COL_PRICE = 4;
    private static final int COL_STOCK = 5;
    private static final int COL_STATUS = 6;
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
            return columnIndex == COL_PIC ? ImageIcon.class : Object.class;
        }
    };
    private final JTable drinksTable = new JTable(drinksModel);
    private final JScrollPane drinksTableScrollPane = new JScrollPane(drinksTable);
    private final List<TableColumn> allDrinkColumns = new ArrayList<>();

    private final JPanel galleryGridPanel = new JPanel(new GridLayout(0, 3, 10, 10));
    private final JPanel galleryWrapperPanel = new JPanel(new BorderLayout());
    private final JScrollPane galleryScrollPane = new JScrollPane(galleryWrapperPanel);
    private final JPanel catalogContentPanel = new JPanel(new BorderLayout());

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
    private final JButton completeSaleButton = new JButton("Complete Sale");
    private final JButton presekButton = new JButton("Presek");
    private final JButton restockButton = new JButton("Restock");
    private final JButton manageMenuButton = new JButton("Manage Menu");
    private final JButton logoutButton = new JButton("Logout");
    private final JButton manageUsersButton = new JButton("Manage Users");

    private final Map<String, ImageIcon> thumbCache = new HashMap<>();
    private final Map<String, ImageIcon> cardIconCache = new HashMap<>();
    private final Map<Long, JPanel> drinkCardsById = new HashMap<>();
    private final ImageIcon thumbPlaceholder = createPlaceholderIcon(THUMB_SIZE, "NO IMG", 10);
    private final ImageIcon cardPlaceholder = createPlaceholderIcon(CARD_IMAGE_SIZE, "NO IMAGE", 13);

    private List<Article> currentArticles = new ArrayList<>();
    private boolean isAdminView = false;
    private Long selectedDrinkId;
    private Long previousSelectedDrinkId;
    private Consumer<Long> onDrinkClickListener;

    public PosMainView() {
        setLayout(new BorderLayout(6, 6));
        setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));

        add(buildTopBar(), BorderLayout.NORTH);

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                buildCatalogPanel(),
                buildTicketPanel()
        );
        splitPane.setResizeWeight(0.62);
        splitPane.setDividerLocation(620);
        add(splitPane, BorderLayout.CENTER);
    }

    public void setOnDrinkClickListener(Consumer<Long> listener) {
        this.onDrinkClickListener = listener;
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
        actionPanel.add(presekButton);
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

        TableColumnModel columnModel = drinksTable.getColumnModel();
        for (int i = 0; i < columnModel.getColumnCount(); i++) {
            allDrinkColumns.add(columnModel.getColumn(i));
        }
        configureDrinkColumns(false);

        galleryGridPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        galleryWrapperPanel.add(galleryGridPanel, BorderLayout.NORTH);
        galleryScrollPane.getVerticalScrollBar().setUnitIncrement(18);
        galleryScrollPane.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updateGalleryColumns();
            }
        });

        updateCatalogViewMode();
        panel.add(catalogContentPanel, BorderLayout.CENTER);
        return panel;
    }

    private void updateCatalogViewMode() {
        catalogContentPanel.removeAll();
        if (isAdminView) {
            catalogContentPanel.add(drinksTableScrollPane, BorderLayout.CENTER);
        } else {
            catalogContentPanel.add(galleryScrollPane, BorderLayout.CENTER);
            updateGalleryColumns();
        }
        catalogContentPanel.revalidate();
        catalogContentPanel.repaint();
    }

    private void updateGalleryColumns() {
        int viewportWidth = galleryScrollPane.getViewport().getWidth();
        if (viewportWidth <= 0) {
            return;
        }
        int cols = Math.max(1, (viewportWidth - 16) / CARD_MIN_WIDTH);
        GridLayout layout = (GridLayout) galleryGridPanel.getLayout();
        if (layout.getColumns() != cols) {
            layout.setColumns(cols);
            galleryGridPanel.revalidate();
        }
    }

    private void rebuildGalleryCards() {
        if (isAdminView) {
            return;
        }
        galleryGridPanel.removeAll();
        drinkCardsById.clear();
        for (Article article : currentArticles) {
            JPanel card = createDrinkCard(article);
            drinkCardsById.put(article.getId(), card);
            galleryGridPanel.add(card);
        }
        previousSelectedDrinkId = selectedDrinkId;
        updateGalleryColumns();
        galleryGridPanel.revalidate();
        galleryGridPanel.repaint();
    }

    private void updateSelectionBorders() {
        Color normalBorder = new Color(214, 219, 226);
        Color activeBorder = new Color(37, 99, 235);
        Border inner = BorderFactory.createEmptyBorder(8, 8, 8, 8);

        if (previousSelectedDrinkId != null && !previousSelectedDrinkId.equals(selectedDrinkId)) {
            JPanel prevCard = drinkCardsById.get(previousSelectedDrinkId);
            if (prevCard != null) {
                Border outer = BorderFactory.createLineBorder(normalBorder, 1, true);
                prevCard.setBorder(BorderFactory.createCompoundBorder(outer, inner));
                prevCard.repaint();
            }
        }

        if (selectedDrinkId != null) {
            JPanel currCard = drinkCardsById.get(selectedDrinkId);
            if (currCard != null) {
                Border outer = BorderFactory.createLineBorder(activeBorder, 2, true);
                currCard.setBorder(BorderFactory.createCompoundBorder(outer, inner));
                currCard.repaint();
            }
        }
        previousSelectedDrinkId = selectedDrinkId;
    }

    private JPanel createDrinkCard(Article article) {
        boolean isSelected = selectedDrinkId != null && selectedDrinkId.equals(article.getId());

        Color bg = Color.WHITE;
        Color borderColor = isSelected ? new Color(37, 99, 235) : new Color(214, 219, 226);

        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(bg);
        Border outer = BorderFactory.createLineBorder(borderColor, isSelected ? 2 : 1, true);
        Border inner = BorderFactory.createEmptyBorder(8, 8, 8, 8);
        card.setBorder(BorderFactory.createCompoundBorder(outer, inner));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel imageLabel = new JLabel(resolveCardIcon(article.getImagePath()), SwingConstants.CENTER);
        imageLabel.setPreferredSize(new Dimension(CARD_IMAGE_SIZE, CARD_IMAGE_SIZE));
        card.add(imageLabel, BorderLayout.CENTER);

        JPanel infoPanel = new JPanel();
        infoPanel.setLayout(new BoxLayout(infoPanel, BoxLayout.Y_AXIS));
        infoPanel.setOpaque(false);

        JLabel nameLabel = new JLabel(article.getName(), SwingConstants.CENTER);
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        nameLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        nameLabel.setForeground(new Color(24, 24, 27));

        JLabel priceLabel = new JLabel(String.format("%.2f", article.getPrice()), SwingConstants.CENTER);
        priceLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        priceLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        priceLabel.setForeground(new Color(63, 63, 70));

        infoPanel.add(nameLabel);
        infoPanel.add(priceLabel);
        card.add(infoPanel, BorderLayout.SOUTH);

        MouseAdapter clickHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getClickCount() >= 1 && SwingUtilities.isLeftMouseButton(e)) {
                    selectedDrinkId = article.getId();
                    updateSelectionBorders();
                    if (onDrinkClickListener != null) {
                        onDrinkClickListener.accept(article.getId());
                    }
                }
            }
        };
        attachClickListenerRecursive(card, clickHandler);
        return card;
    }

    private void attachClickListenerRecursive(Component comp, MouseAdapter listener) {
        comp.addMouseListener(listener);
        if (comp instanceof JPanel) {
            for (Component child : ((JPanel) comp).getComponents()) {
                attachClickListenerRecursive(child, listener);
            }
        }
    }

    private void configureDrinkColumns(boolean fullDetails) {
        TableColumnModel columnModel = drinksTable.getColumnModel();
        while (columnModel.getColumnCount() > 0) {
            columnModel.removeColumn(columnModel.getColumn(0));
        }

        if (fullDetails) {
            for (TableColumn col : allDrinkColumns) {
                columnModel.addColumn(col);
            }
            TableColumn picCol = columnModel.getColumn(COL_PIC);
            picCol.setPreferredWidth(60);
            picCol.setMaxWidth(72);
        } else {
            TableColumn picCol = allDrinkColumns.get(COL_PIC);
            picCol.setPreferredWidth(64);
            picCol.setMaxWidth(76);
            columnModel.addColumn(picCol);
            columnModel.addColumn(allDrinkColumns.get(COL_DRINK));
            columnModel.addColumn(allDrinkColumns.get(COL_PRICE));
        }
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
                label.setIcon(value instanceof ImageIcon ? (ImageIcon) value : thumbPlaceholder);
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
        Object statusObj = table.getModel().getValueAt(modelRow, COL_STATUS);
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
        return resolveScaledIcon(imagePath, THUMB_SIZE, thumbCache, thumbPlaceholder);
    }

    private ImageIcon resolveCardIcon(String imagePath) {
        return resolveScaledIcon(imagePath, CARD_IMAGE_SIZE, cardIconCache, cardPlaceholder);
    }

    private ImageIcon resolveScaledIcon(
            String imagePath,
            int targetSize,
            Map<String, ImageIcon> cache,
            ImageIcon fallback
    ) {
        if (imagePath == null || imagePath.trim().isEmpty()) {
            return fallback;
        }
        String key = imagePath.trim();
        if (cache.containsKey(key)) {
            return cache.get(key);
        }

        Path candidate = Paths.get(key);
        if (!candidate.isAbsolute() && !Files.exists(candidate)) {
            candidate = DRINK_IMAGES_DIR.resolve(key);
        }
        if (!Files.exists(candidate) || !Files.isRegularFile(candidate)) {
            cache.put(key, fallback);
            return fallback;
        }

        ImageIcon raw = new ImageIcon(candidate.toAbsolutePath().toString());
        int rawW = raw.getIconWidth();
        int rawH = raw.getIconHeight();
        if (rawW <= 0 || rawH <= 0) {
            cache.put(key, fallback);
            return fallback;
        }

        double scale = Math.min((double) targetSize / rawW, (double) targetSize / rawH);
        int drawW = Math.max(1, (int) Math.round(rawW * scale));
        int drawH = Math.max(1, (int) Math.round(rawH * scale));
        int x = (targetSize - drawW) / 2;
        int y = (targetSize - drawH) / 2;

        BufferedImage scaled = new BufferedImage(targetSize, targetSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = scaled.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(raw.getImage(), x, y, drawW, drawH, null);
        g2.dispose();

        ImageIcon icon = new ImageIcon(scaled);
        cache.put(key, icon);
        return icon;
    }

    private ImageIcon createPlaceholderIcon(int size, String text, int fontSize) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setColor(new Color(235, 238, 242));
        g2.fillRect(0, 0, size, size);
        g2.setColor(new Color(170, 178, 188));
        g2.drawRect(0, 0, size - 1, size - 1);
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, fontSize));
        g2.setColor(new Color(110, 118, 128));
        int textWidth = g2.getFontMetrics().stringWidth(text);
        g2.drawString(text, Math.max(4, (size - textWidth) / 2), size / 2 + fontSize / 3);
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
        currentArticles = new ArrayList<>(articles);
        thumbCache.clear();
        cardIconCache.clear();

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
        rebuildGalleryCards();
    }

    public void applyRolePermissions(User user) {
        boolean canManageInventory = user != null && user.canManageInventory();
        boolean canManageUsers = user != null && user.canManageUsers();
        isAdminView = user != null && user.getRole() == Role.ADMIN;

        presekButton.setVisible(isAdminView);
        manageMenuButton.setVisible(canManageInventory);
        restockButton.setVisible(canManageInventory);
        manageUsersButton.setVisible(canManageUsers);

        configureDrinkColumns(isAdminView);
        updateCatalogViewMode();
        if (!isAdminView) {
            rebuildGalleryCards();
        }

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
        if (row >= 0) {
            int modelRow = drinksTable.convertRowIndexToModel(row);
            return ((Number) drinksModel.getValueAt(modelRow, COL_ID)).longValue();
        }
        return selectedDrinkId;
    }

    public Long getSelectedTicketItemId() {
        int row = ticketTable.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int modelRow = ticketTable.convertRowIndexToModel(row);
        return ((Number) ticketModel.getValueAt(modelRow, 0)).longValue();
    }

    public void setTotal(double total) {
        totalLabel.setText(String.format("Total: %.2f", total));
    }
}