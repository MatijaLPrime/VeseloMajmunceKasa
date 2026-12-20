package org.example.mvc.controller;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import org.example.dao.ArticleDAO;
import org.example.dao.CategoryDAO;
import org.example.dao.SaleDAO;
import org.example.dao.UserDAO;
import org.example.mvc.model.*;
import org.example.mvc.view.CatalogManagementDialog;
import org.example.mvc.view.PosMainView;
import org.example.mvc.view.PresekDialog;
import org.example.mvc.view.UserManagementDialog;
import org.example.observer.MessageGenerator;

public class PosController {
    private static final Path DRINK_IMAGES_DIR = Paths.get("data", "images", "drinks");

    private final CategoryDAO categoryDAO;
    private final ArticleDAO articleDAO;
    private final SaleDAO saleDAO;
    private final UserDAO userDAO;
    private final PosMainView posMainView;
    private final MessageGenerator messageGenerator;

    private final Map<Long, Article> articleById = new LinkedHashMap<>();
    private final Map<Article, Integer> currentTicket = new LinkedHashMap<>();
    private final Timer ticketRefreshTimer;
    private User activeUser;

    public PosController(
            CategoryDAO categoryDAO,
            ArticleDAO articleDAO,
            SaleDAO saleDAO,
            UserDAO userDAO,
            PosMainView posMainView,
            MessageGenerator messageGenerator
    ) {
        this.categoryDAO = categoryDAO;
        this.articleDAO = articleDAO;
        this.saleDAO = saleDAO;
        this.userDAO = userDAO;
        this.posMainView = posMainView;
        this.messageGenerator = messageGenerator;

        this.ticketRefreshTimer = new Timer(15, e -> flushTicketView());
        this.ticketRefreshTimer.setRepeats(false);

        bindEvents();
    }

    private void bindEvents() {
        posMainView.setOnDrinkClickListener(this::addDrinkById);
        posMainView.getCategoryFilter().addActionListener(e -> refreshArticlesView());
        posMainView.getCompleteSaleButton().addActionListener(e -> completeSale());
        posMainView.getPresekButton().addActionListener(e -> openPresekDialog());
        posMainView.getRestockButton().addActionListener(e -> restockSelectedDrink());
        posMainView.getManageMenuButton().addActionListener(e -> openCatalogManager());
        posMainView.getManageUsersButton().addActionListener(e -> openUserManager());

        posMainView.getDrinksTable().setFocusable(false);
        posMainView.getTicketTable().setFocusable(false);

        posMainView.getDrinksTable().addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getClickCount() >= 1 && SwingUtilities.isLeftMouseButton(e)) {
                    int viewRow = posMainView.getDrinksTable().rowAtPoint(e.getPoint());
                    if (viewRow >= 0) {
                        posMainView.getDrinksTable().setRowSelectionInterval(viewRow, viewRow);
                        int modelRow = posMainView.getDrinksTable().convertRowIndexToModel(viewRow);
                        Long drinkId = ((Number) posMainView.getDrinksModel().getValueAt(modelRow, 0)).longValue();
                        addDrinkById(drinkId);
                    }
                }
            }
        });

        posMainView.getTicketTable().addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getClickCount() >= 1 && SwingUtilities.isLeftMouseButton(e)) {
                    int viewRow = posMainView.getTicketTable().rowAtPoint(e.getPoint());
                    if (viewRow >= 0) {
                        posMainView.getTicketTable().setRowSelectionInterval(viewRow, viewRow);
                        int modelRow = posMainView.getTicketTable().convertRowIndexToModel(viewRow);
                        Long itemId = ((Number) posMainView.getTicketModel().getValueAt(modelRow, 0)).longValue();
                        removeTicketItemById(itemId);
                    }
                }
            }
        });
    }

    public void onUserLoggedIn(User user) {
        this.activeUser = user;
        posMainView.applyRolePermissions(user);
        clearTicket();
        loadCatalog();
    }

    public void onUserLoggedOut() {
        this.activeUser = null;
        posMainView.applyRolePermissions(null);
        clearTicket();
    }

    public void loadCatalog() {
        List<Category> categories = categoryDAO.findAllActive();
        posMainView.setCategories(categories);

        List<Article> articles = articleDAO.findAll();
        articleById.clear();
        for (Article article : articles) {
            articleById.put(article.getId(), article);
        }
        refreshArticlesView();
    }

    private void refreshArticlesView() {
        String selectedCategory = posMainView.getSelectedCategory();
        List<Article> filtered = new ArrayList<>();
        for (Article article : articleById.values()) {
            String catName = article.getCategory() != null ? article.getCategory().getName() : "";
            if ("All".equals(selectedCategory) || selectedCategory.equals(catName)) {
                filtered.add(article);
            }
        }
        posMainView.setArticles(filtered);
    }

    private void addDrinkById(Long drinkId) {
        if (drinkId == null) {
            return;
        }

        Article article = articleById.get(drinkId);
        if (article == null) {
            messageGenerator.warning("Unavailable", "Selected drink is no longer available.");
            return;
        }

        int currentQty = currentTicket.getOrDefault(article, 0);
        int nextQty = currentQty + 1;
        if (nextQty > article.getStockQty()) {
            messageGenerator.warning(
                    "Insufficient Stock",
                    "Only " + article.getStockQty() + " left for " + article.getName() + "."
            );
            return;
        }

        currentTicket.put(article, nextQty);
        refreshTicketView();
    }

    private void removeTicketItemById(Long itemId) {
        if (itemId == null) {
            return;
        }

        Article target = null;
        for (Article article : currentTicket.keySet()) {
            if (article.getId() == itemId) {
                target = article;
                break;
            }
        }

        if (target != null) {
            int qty = currentTicket.get(target);
            if (qty > 1) {
                currentTicket.put(target, qty - 1);
            } else {
                currentTicket.remove(target);
            }
            refreshTicketView();
        }
    }

    private void completeSale() {
        ticketRefreshTimer.stop();
        flushTicketView();

        if (activeUser == null) {
            messageGenerator.warning("Not Signed In", "Log in before completing a sale.");
            return;
        }
        if (currentTicket.isEmpty()) {
            messageGenerator.warning("Empty Order", "Add at least one drink to the ticket.");
            return;
        }

        double total = 0.0;
        int totalItems = 0;
        StringBuilder lines = new StringBuilder();
        lines.append("Waiter: ").append(activeUser.getUsername()).append("\n");
        lines.append("--------------------------------------------------\n");
        for (Map.Entry<Article, Integer> entry : currentTicket.entrySet()) {
            Article article = entry.getKey();
            int qty = entry.getValue();
            double subtotal = article.getPrice() * qty;
            total += subtotal;
            totalItems += qty;
            lines.append(String.format(
                    "%2d x %-24s %8.2f%n",
                    qty,
                    article.getName(),
                    subtotal
            ));
        }
        lines.append("--------------------------------------------------\n");
        lines.append(String.format("Items: %d   |   TOTAL: %.2f%n", totalItems, total));
        lines.append("\nDouble-check everything above before charging.\nDo you want to complete this sale?");

        JTextArea summaryArea = new JTextArea(lines.toString());
        summaryArea.setEditable(false);
        summaryArea.setOpaque(false);
        summaryArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));

        JScrollPane scrollPane = new JScrollPane(summaryArea);
        scrollPane.setPreferredSize(new Dimension(460, 260));
        scrollPane.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JPanel dialogContent = new JPanel(new BorderLayout(0, 10));
        dialogContent.setPreferredSize(new Dimension(480, 310));

        JLabel header = new JLabel("Review Order Before Completing Sale");
        header.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 17));
        dialogContent.add(header, BorderLayout.NORTH);
        dialogContent.add(scrollPane, BorderLayout.CENTER);

        Window owner = SwingUtilities.getWindowAncestor(posMainView);
        int confirm = JOptionPane.showConfirmDialog(
                owner,
                dialogContent,
                "Confirm Sale",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            messageGenerator.info("Sale Cancelled", "Order was not completed.");
            return;
        }

        Optional<Long> saleId = saleDAO.recordSale(activeUser.getId(), currentTicket);
        if (saleId.isPresent()) {
            messageGenerator.info("Sale Completed", "Saved sale #" + saleId.get() + ".");
            clearTicket();
            loadCatalog();
        }
    }

    private void openPresekDialog() {
        if (activeUser == null || activeUser.getRole() != Role.ADMIN) {
            messageGenerator.warning("Permission Denied", "Only an admin can view the sales presek.");
            return;
        }

        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(posMainView);
        List<User> users = userDAO.findAllUsers();
        List<Article> articles = articleDAO.findAll();

        PresekDialog dialog = new PresekDialog(owner, users, articles, saleDAO::getPresekReport);
        dialog.setVisible(true);
    }

    private void restockSelectedDrink() {
        if (activeUser == null || !activeUser.canManageInventory()) {
            messageGenerator.warning("Permission Denied", "Only an admin can restock inventory.");
            return;
        }

        Long drinkId = posMainView.getSelectedDrinkId();
        if (drinkId == null) {
            messageGenerator.warning("No Selection", "Select a drink to restock.");
            return;
        }

        Article article = articleById.get(drinkId);
        if (article == null) {
            return;
        }

        Component parent = SwingUtilities.getWindowAncestor(posMainView);
        String input = JOptionPane.showInputDialog(
                parent,
                "Enter quantity to add for \"" + article.getName() + "\" (current: " + article.getStockQty() + "):",
                "Restock Drink",
                JOptionPane.PLAIN_MESSAGE
        );

        if (input == null) {
            return;
        }

        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            messageGenerator.warning("Invalid Quantity", "Enter a positive whole number to restock.");
            return;
        }

        final int addQty;
        try {
            addQty = Integer.parseInt(trimmed);
        } catch (NumberFormatException ex) {
            messageGenerator.warning("Invalid Quantity", "Enter a valid whole number (e.g., 10 or 24).");
            return;
        }

        if (addQty <= 0) {
            messageGenerator.warning("Invalid Quantity", "Restock quantity must be greater than 0.");
            return;
        }

        int updatedQty;
        try {
            updatedQty = Math.addExact(article.getStockQty(), addQty);
        } catch (ArithmeticException ex) {
            messageGenerator.warning("Invalid Quantity", "Stock quantity is too large.");
            return;
        }

        if (articleDAO.updateStock(article.getId(), updatedQty)) {
            article.setStockQty(updatedQty);
            messageGenerator.stockUpdated(article);
            refreshArticlesView();
        }
    }

    private void clearTicket() {
        ticketRefreshTimer.stop();
        currentTicket.clear();
        flushTicketView();
    }

    private void refreshTicketView() {
        ticketRefreshTimer.restart();
    }

    private void flushTicketView() {
        DefaultTableModel model = posMainView.getTicketModel();
        model.setRowCount(0);

        double total = 0.0;
        for (Map.Entry<Article, Integer> entry : currentTicket.entrySet()) {
            Article article = entry.getKey();
            int qty = entry.getValue();
            double subtotal = article.getPrice() * qty;
            total += subtotal;
            model.addRow(new Object[]{
                    article.getId(),
                    article.getName(),
                    qty,
                    String.format("%.2f", article.getPrice()),
                    String.format("%.2f", subtotal)
            });
        }
        posMainView.setTotal(total);
    }

    private void openCatalogManager() {
        if (activeUser == null || !activeUser.canManageInventory()) {
            messageGenerator.warning("Permission Denied", "Only an admin can manage menu items.");
            return;
        }

        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(posMainView);
        CatalogManagementDialog dialog = new CatalogManagementDialog(owner);
        dialog.setCategories(categoryDAO.findAllActive());
        dialog.setArticles(articleDAO.findAll());

        dialog.getAddCategoryButton().addActionListener(e -> {
            if (categoryDAO.insert(dialog.getNewCategoryName()).isPresent()) {
                dialog.clearCategoryInput();
                dialog.setCategories(categoryDAO.findAllActive());
                loadCatalog();
            }
        });

        dialog.getAddDrinkButton().addActionListener(e -> {
            try {
                Category category = dialog.getSelectedDrinkCategory();
                String name = dialog.getDrinkName() != null ? dialog.getDrinkName().trim() : "";
                if (name.isEmpty()) {
                    messageGenerator.warning("Invalid Input", "Enter a drink name.");
                    return;
                }
                if (category == null) {
                    messageGenerator.warning("Invalid Input", "Select a category.");
                    return;
                }

                double price = Double.parseDouble(dialog.getDrinkPriceText().trim());
                int stock = Integer.parseInt(dialog.getDrinkStockText().trim());
                int threshold = Integer.parseInt(dialog.getDrinkThresholdText().trim());

                if (price < 0 || stock < 0 || threshold < 0) {
                    messageGenerator.warning("Invalid Input", "Price, stock, and low-stock alert cannot be negative.");
                    return;
                }

                Optional<Article> existingOpt = articleDAO.findByName(name);
                if (existingOpt.isPresent()) {
                    messageGenerator.error(
                            "Drink Already Exists",
                            "A drink named \"" + existingOpt.get().getName() + "\" already exists on the menu.",
                            null
                    );
                    return;
                }

                String rawImageInput = dialog.getDrinkImagePathText() != null
                        ? dialog.getDrinkImagePathText().trim()
                        : "";
                String storedImagePath = resolveAndStoreDrinkImage(rawImageInput, name);
                if (storedImagePath == null && !rawImageInput.isEmpty()) {
                    return;
                }

                Drink drink = new Drink();
                drink.setCategory(category);
                drink.setName(name);
                drink.setPrice(price);
                drink.setStockQty(stock);
                drink.setLowStockThreshold(threshold);
                drink.setImagePath(storedImagePath);

                Optional<Article> inserted = articleDAO.insertDrink(drink);
                if (inserted.isPresent()) {
                    dialog.clearDrinkInputs();
                    dialog.setArticles(articleDAO.findAll());
                    loadCatalog();
                } else if (storedImagePath != null) {
                    deleteCopiedImageQuietly(storedImagePath);
                }
            } catch (NumberFormatException ex) {
                messageGenerator.warning(
                        "Invalid Input",
                        "Enter valid numbers for price, initial stock, and low-stock alert."
                );
            }
        });

        dialog.getRemoveDrinkButton().addActionListener(e -> {
            Long selectedId = dialog.getSelectedDrinkId();
            if (selectedId == null) {
                messageGenerator.warning("No Selection", "Select a drink from the table to delete.");
                return;
            }

            String drinkName = dialog.getSelectedDrinkName();
            int confirm = JOptionPane.showConfirmDialog(
                    dialog,
                    "Permanently delete \"" + drinkName + "\" from the menu?",
                    "Confirm Drink Deletion",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }

            if (articleDAO.delete(selectedId)) {
                currentTicket.entrySet().removeIf(entry -> entry.getKey().getId() == selectedId);
                refreshTicketView();
                dialog.setArticles(articleDAO.findAll());
                loadCatalog();
                messageGenerator.info("Drink Deleted", "Deleted \"" + drinkName + "\" from the menu.");
            }
        });

        dialog.setVisible(true);
    }

    private String resolveAndStoreDrinkImage(String rawInput, String drinkName) {
        if (rawInput.isEmpty()) {
            return null;
        }

        try {
            Files.createDirectories(DRINK_IMAGES_DIR);

            Path source = Paths.get(rawInput);
            if (!source.isAbsolute() && !Files.exists(source)) {
                Path inFolder = DRINK_IMAGES_DIR.resolve(rawInput);
                if (Files.isRegularFile(inFolder)) {
                    return "data/images/drinks/" + inFolder.getFileName().toString();
                }
            }

            if (!Files.isRegularFile(source)) {
                messageGenerator.warning("Invalid Image", "Selected image file does not exist.");
                return null;
            }

            Path normalizedDir = DRINK_IMAGES_DIR.toAbsolutePath().normalize();
            Path normalizedSource = source.toAbsolutePath().normalize();
            if (normalizedSource.startsWith(normalizedDir)
                    && normalizedSource.getParent().equals(normalizedDir)) {
                return "data/images/drinks/" + normalizedSource.getFileName().toString();
            }

            String originalName = source.getFileName().toString();
            String ext = "";
            int dot = originalName.lastIndexOf('.');
            if (dot >= 0) {
                ext = originalName.substring(dot).toLowerCase();
            }
            String slug = drinkName.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
            if (slug.isEmpty()) {
                slug = "drink";
            }
            String targetName = slug + "-" + System.currentTimeMillis() + ext;
            Path target = DRINK_IMAGES_DIR.resolve(targetName);

            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return "data/images/drinks/" + targetName;
        } catch (IOException ex) {
            messageGenerator.error("Image Error", "Failed to copy drink image.", ex);
            return null;
        }
    }

    private void deleteCopiedImageQuietly(String storedImagePath) {
        try {
            Path target = Paths.get(storedImagePath).toAbsolutePath().normalize();
            Path allowedDir = DRINK_IMAGES_DIR.toAbsolutePath().normalize();
            if (target.startsWith(allowedDir) && !target.equals(allowedDir)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
        }
    }

    private void openUserManager() {
        if (activeUser == null || !activeUser.canManageUsers()) {
            messageGenerator.warning("Permission Denied", "Only an admin can create users.");
            return;
        }

        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(posMainView);
        UserManagementDialog dialog = new UserManagementDialog(owner);

        dialog.getCreateUserButton().addActionListener(e -> {
            String username = dialog.getUsernameInput();
            String password = dialog.getPasswordInput();
            Role role = dialog.getSelectedRole();

            if (username.isEmpty() || password.isEmpty()) {
                messageGenerator.warning("Missing Fields", "Enter both a username and a password.");
                return;
            }

            Optional<User> created = userDAO.createUser(username, password, role);
            if (created.isPresent()) {
                messageGenerator.info(
                        "User Created",
                        "Created " + created.get().getRole() + " account '" + created.get().getUsername() + "'."
                );
                dialog.clearInputs();
            }
        });

        dialog.setVisible(true);
    }
}