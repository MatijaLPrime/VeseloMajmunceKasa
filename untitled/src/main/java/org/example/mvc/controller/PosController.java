package org.example.mvc.controller;

import java.awt.*;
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
import org.example.mvc.view.UserManagementDialog;
import org.example.observer.MessageGenerator;

public class PosController {
    private final CategoryDAO categoryDAO;
    private final ArticleDAO articleDAO;
    private final SaleDAO saleDAO;
    private final UserDAO userDAO;
    private final PosMainView posMainView;
    private final MessageGenerator messageGenerator;

    private final Map<Long, Article> articleById = new LinkedHashMap<>();
    private final Map<Article, Integer> currentTicket = new LinkedHashMap<>();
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

        bindEvents();
    }

    private void bindEvents() {
        posMainView.getCategoryFilter().addActionListener(e -> refreshArticlesView());
        posMainView.getAddToTicketButton().addActionListener(e -> addSelectedDrinkToTicket());
        posMainView.getRemoveItemButton().addActionListener(e -> removeSelectedTicketItem());
        posMainView.getCompleteSaleButton().addActionListener(e -> completeSale());
        posMainView.getRestockButton().addActionListener(e -> restockSelectedDrink());
        posMainView.getManageMenuButton().addActionListener(e -> openCatalogManager());
        posMainView.getManageUsersButton().addActionListener(e-> openUserManager());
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

        List<Article> articles = articleDAO.findAllActive();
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

    private void addSelectedDrinkToTicket() {
        Long drinkId = posMainView.getSelectedDrinkId();
        if (drinkId == null) {
            messageGenerator.warning("No Selection", "Select a drink from the list first.");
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

    private void removeSelectedTicketItem() {
        Long itemId = posMainView.getSelectedTicketItemId();
        if (itemId == null) {
            messageGenerator.warning("No Selection", "Select an item in the current order to remove.");
            return;
        }

        long targetId = itemId;
        Article target = null;
        for (Article article : currentTicket.keySet()) {
            if (article.getId() == targetId) {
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
        if (activeUser == null) {
            messageGenerator.warning("Not Signed In", "Log in before completing a sale.");
            return;
        }
        if (currentTicket.isEmpty()) {
            messageGenerator.warning("Empty Order", "Add at least one drink to the ticket.");
            return;
        }

        Optional<Long> saleId = saleDAO.recordSale(activeUser.getId(), currentTicket);
        if (saleId.isPresent()) {
            messageGenerator.info("Sale Completed", "Saved sale #" + saleId.get() + ".");
            clearTicket();
            loadCatalog();
        }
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
            return; // User cancelled or closed dialog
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
        currentTicket.clear();
        refreshTicketView();
    }

    private void refreshTicketView() {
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
        dialog.setArticles(articleDAO.findAllActive());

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
                String name = dialog.getDrinkName();
                double price = Double.parseDouble(dialog.getDrinkPriceText().trim());
                int stock = Integer.parseInt(dialog.getDrinkStockText().trim());
                int threshold = Integer.parseInt(dialog.getDrinkThresholdText().trim());

                Drink drink = new Drink();
                drink.setCategory(category);
                drink.setName(name);
                drink.setPrice(price);
                drink.setStockQty(stock);
                drink.setLowStockThreshold(threshold);
                drink.setActive(true);

                if (articleDAO.insertDrink(drink).isPresent()) {
                    dialog.clearDrinkInputs();
                    dialog.setArticles(articleDAO.findAllActive());
                    loadCatalog();
                }
            } catch (NumberFormatException ex) {
                messageGenerator.warning(
                        "Invalid Input",
                        "Enter valid numbers for price, initial stock, and low-stock alert."
                );
            }
        });

        dialog.setVisible(true);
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