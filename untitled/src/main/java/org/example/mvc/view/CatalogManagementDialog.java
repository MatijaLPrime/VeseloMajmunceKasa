package org.example.mvc.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import org.example.mvc.model.Article;
import org.example.mvc.model.Category;

public class CatalogManagementDialog extends JDialog {
    private final JTextField categoryNameField = new JTextField(18);
    private final JButton addCategoryButton = new JButton("Add Category");
    private final DefaultTableModel categoriesModel = new DefaultTableModel(
            new Object[]{"ID", "Category Name"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JComboBox<Category> drinkCategoryCombo = new JComboBox<>();
    private final JTextField drinkNameField = new JTextField(16);
    private final JTextField drinkPriceField = new JTextField(8);
    private final JTextField drinkStockField = new JTextField(6);
    private final JTextField drinkThresholdField = new JTextField("5", 6);
    private final JTextField drinkImagePathField = new JTextField(18);
    private final JButton browseImageButton = new JButton("Browse...");
    private final JButton clearImageButton = new JButton("Clear");
    private final JButton addDrinkButton = new JButton("Add Drink");

    private final DefaultTableModel articlesModel = new DefaultTableModel(
            new Object[]{"ID", "Drink", "Category", "Price", "Stock", "Low Alert"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable articlesTable = new JTable(articlesModel);
    private final JButton removeDrinkButton = new JButton("Remove Selected Drink");

    public CatalogManagementDialog(JFrame owner) {
        super(owner, "Menu & Inventory Setup", true);
        setSize(720, 480);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(6, 6));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Drinks", buildDrinksTab());
        tabs.addTab("Categories", buildCategoriesTab());

        add(tabs, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton closeButton = new JButton("Close");
        closeButton.addActionListener(e -> dispose());
        footer.add(closeButton);
        add(footer, BorderLayout.SOUTH);

        bindImagePicker();
    }

    private void bindImagePicker() {
        browseImageButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter(
                    "Images (PNG, JPG, JPEG, GIF)", "png", "jpg", "jpeg", "gif"
            ));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                drinkImagePathField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });

        clearImageButton.addActionListener(e -> drinkImagePathField.setText(""));
    }

    private JPanel buildCategoriesTab() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        form.add(new JLabel("New Category:"));
        form.add(categoryNameField);
        form.add(addCategoryButton);

        JTable table = new JTable(categoriesModel);
        table.setRowHeight(22);

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildDrinksTab() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createTitledBorder("Add New Drink"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        gbc.gridy = 0;
        form.add(new JLabel("Category:"), gbc);
        gbc.gridx = 1;
        form.add(drinkCategoryCombo, gbc);

        gbc.gridx = 2;
        form.add(new JLabel("Name:"), gbc);
        gbc.gridx = 3;
        form.add(drinkNameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        form.add(new JLabel("Price:"), gbc);
        gbc.gridx = 1;
        form.add(drinkPriceField, gbc);

        gbc.gridx = 2;
        form.add(new JLabel("Initial Stock:"), gbc);
        gbc.gridx = 3;
        form.add(drinkStockField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        form.add(new JLabel("Low Stock Alert:"), gbc);
        gbc.gridx = 1;
        form.add(drinkThresholdField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 3;
        form.add(new JLabel("Image (optional):"), gbc);
        gbc.gridx = 1;
        gbc.gridwidth = 3;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        JPanel imageRow = new JPanel(new BorderLayout(6, 0));
        imageRow.add(drinkImagePathField, BorderLayout.CENTER);
        JPanel imageButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        imageButtons.add(browseImageButton);
        imageButtons.add(clearImageButton);
        imageRow.add(imageButtons, BorderLayout.EAST);
        form.add(imageRow, gbc);

        gbc.gridwidth = 1;
        gbc.fill = GridBagConstraints.NONE;
        gbc.gridx = 3;
        gbc.gridy = 4;
        gbc.anchor = GridBagConstraints.EAST;
        form.add(addDrinkButton, gbc);

        articlesTable.setRowHeight(22);
        articlesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel tableActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        tableActions.add(removeDrinkButton);

        panel.add(form, BorderLayout.NORTH);
        panel.add(new JScrollPane(articlesTable), BorderLayout.CENTER);
        panel.add(tableActions, BorderLayout.SOUTH);
        return panel;
    }

    public void setCategories(List<Category> categories) {
        categoriesModel.setRowCount(0);
        drinkCategoryCombo.removeAllItems();
        for (Category c : categories) {
            categoriesModel.addRow(new Object[]{c.getId(), c.getName()});
            drinkCategoryCombo.addItem(c);
        }
    }

    public void setArticles(List<Article> articles) {
        articlesModel.setRowCount(0);
        for (Article a : articles) {
            articlesModel.addRow(new Object[]{
                    a.getId(),
                    a.getName(),
                    a.getCategory() != null ? a.getCategory().getName() : "",
                    String.format("%.2f", a.getPrice()),
                    a.getStockQty(),
                    a.getLowStockThreshold()
            });
        }
    }

    public String getNewCategoryName() {
        return categoryNameField.getText();
    }

    public void clearCategoryInput() {
        categoryNameField.setText("");
    }

    public Category getSelectedDrinkCategory() {
        return (Category) drinkCategoryCombo.getSelectedItem();
    }

    public String getDrinkName() {
        return drinkNameField.getText();
    }

    public String getDrinkPriceText() {
        return drinkPriceField.getText();
    }

    public String getDrinkStockText() {
        return drinkStockField.getText();
    }

    public String getDrinkThresholdText() {
        return drinkThresholdField.getText();
    }

    public String getDrinkImagePathText() {
        return drinkImagePathField.getText();
    }

    public void clearDrinkInputs() {
        drinkNameField.setText("");
        drinkPriceField.setText("");
        drinkStockField.setText("");
        drinkThresholdField.setText("5");
        drinkImagePathField.setText("");
    }

    public Long getSelectedDrinkId() {
        int viewRow = articlesTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = articlesTable.convertRowIndexToModel(viewRow);
        return (Long) articlesModel.getValueAt(modelRow, 0);
    }

    public String getSelectedDrinkName() {
        int viewRow = articlesTable.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = articlesTable.convertRowIndexToModel(viewRow);
        Object val = articlesModel.getValueAt(modelRow, 1);
        return val != null ? val.toString() : "";
    }

    public JButton getAddCategoryButton() {
        return addCategoryButton;
    }

    public JButton getAddDrinkButton() {
        return addDrinkButton;
    }

    public JButton getRemoveDrinkButton() {
        return removeDrinkButton;
    }
}
