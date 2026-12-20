package org.example.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.example.config.DatabaseConfig;
import org.example.mvc.model.Article;
import org.example.mvc.model.Category;
import org.example.mvc.model.Drink;
import org.example.observer.MessageGenerator;

public class ArticleDAO {
    private final MessageGenerator messageGenerator;

    public ArticleDAO(MessageGenerator messageGenerator) {
        this.messageGenerator = messageGenerator;
    }

    public List<Article> findAllActive() {
        String sql = "SELECT a.id, a.name, a.price, a.stock_qty, a.low_stock_threshold, a.image_path, a.active, "
                + "c.id AS cat_id, c.name AS cat_name, c.active AS cat_active "
                + "FROM articles a "
                + "JOIN categories c ON a.category_id = c.id "
                + "WHERE a.active = 1 "
                + "ORDER BY c.name ASC, a.name ASC";
        List<Article> articles = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                articles.add(mapRow(rs));
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to load articles.", e);
        }
        return articles;
    }

    public Optional<Article> findById(long id) {
        String sql = "SELECT a.id, a.name, a.price, a.stock_qty, a.low_stock_threshold, a.image_path, a.active, "
                + "c.id AS cat_id, c.name AS cat_name, c.active AS cat_active "
                + "FROM articles a "
                + "JOIN categories c ON a.category_id = c.id "
                + "WHERE a.id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to find article by ID.", e);
        }
        return Optional.empty();
    }

    public Optional<Article> findByName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String sql = "SELECT a.id, a.name, a.price, a.stock_qty, a.low_stock_threshold, a.image_path, a.active, "
                + "c.id AS cat_id, c.name AS cat_name, c.active AS cat_active "
                + "FROM articles a "
                + "JOIN categories c ON a.category_id = c.id "
                + "WHERE LOWER(TRIM(a.name)) = LOWER(TRIM(?)) "
                + "LIMIT 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, name.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to look up drink '" + name + "'.", e);
        }
        return Optional.empty();
    }

    public Optional<Article> insertDrink(Drink drink) {
        if (drink == null || drink.getCategory() == null || drink.getName() == null || drink.getName().isBlank()) {
            messageGenerator.warning("Validation", "Select a category and enter a drink name.");
            return Optional.empty();
        }
        if (drink.getPrice() < 0 || drink.getStockQty() < 0 || drink.getLowStockThreshold() < 0) {
            messageGenerator.warning("Validation", "Price, stock, and threshold cannot be negative.");
            return Optional.empty();
        }

        String trimmedName = drink.getName().trim();
        String normalizedPath = normalizeImagePath(drink.getImagePath());
        drink.setName(trimmedName);
        drink.setImagePath(normalizedPath);
        drink.setActive(true);

        String sql = "INSERT INTO articles (category_id, name, price, stock_qty, low_stock_threshold, image_path, active) "
                + "VALUES (?, ?, ?, ?, ?, ?, 1)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, drink.getCategory().getId());
            stmt.setString(2, trimmedName);
            stmt.setDouble(3, drink.getPrice());
            stmt.setInt(4, drink.getStockQty());
            stmt.setInt(5, drink.getLowStockThreshold());
            stmt.setString(6, normalizedPath);

            int affected = stmt.executeUpdate();
            if (affected == 0) {
                return Optional.empty();
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    drink.setId(keys.getLong(1));
                    messageGenerator.info("Drink Added", "Added '" + trimmedName + "' to menu.");
                    return Optional.of(drink);
                }
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to insert article '" + trimmedName + "'.", e);
        }
        return Optional.empty();
    }

    public boolean reactivateDrink(long articleId, long categoryId, double price, int stockQty, int lowStockThreshold) {
        String sql = "UPDATE articles SET category_id = ?, price = ?, stock_qty = ?, low_stock_threshold = ?, active = 1 "
                + "WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, categoryId);
            stmt.setDouble(2, price);
            stmt.setInt(3, stockQty);
            stmt.setInt(4, lowStockThreshold);
            stmt.setLong(5, articleId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to reactivate drink.", e);
            return false;
        }
    }

    public boolean updateImagePath(long articleId, String imagePath) {
        String normalizedPath = normalizeImagePath(imagePath);
        String sql = "UPDATE articles SET image_path = ? WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, normalizedPath);
            stmt.setLong(2, articleId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to update image path for article ID " + articleId + ".", e);
            return false;
        }
    }

    public boolean updateStock(long articleId, int newStockQty) {
        String sql = "UPDATE articles SET stock_qty = ? WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, newStockQty);
            stmt.setLong(2, articleId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to update stock for article ID " + articleId + ".", e);
            return false;
        }
    }

    public boolean deactivate(long articleId) {
        String sql = "UPDATE articles SET active = 0 WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, articleId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to remove drink from menu.", e);
            return false;
        }
    }

    private String normalizeImagePath(String imagePath) {
        if (imagePath == null) {
            return null;
        }
        String trimmed = imagePath.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Article mapRow(ResultSet rs) throws SQLException {
        Category category = new Category(
                rs.getLong("cat_id"),
                rs.getString("cat_name"),
                rs.getInt("cat_active") == 1
        );
        Drink drink = new Drink();
        drink.setId(rs.getLong("id"));
        drink.setName(rs.getString("name"));
        drink.setPrice(rs.getDouble("price"));
        drink.setStockQty(rs.getInt("stock_qty"));
        drink.setLowStockThreshold(rs.getInt("low_stock_threshold"));
        drink.setImagePath(rs.getString("image_path"));
        drink.setCategory(category);
        drink.setActive(rs.getInt("active") == 1);
        return drink;
    }
}
