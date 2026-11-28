package org.example.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Map;
import java.util.Optional;
import org.example.config.DatabaseConfig;
import org.example.mvc.model.Article;
import org.example.observer.MessageGenerator;

public class SaleDAO {
    private final MessageGenerator messageGenerator;
    private final ArticleDAO articleDAO;

    public SaleDAO(MessageGenerator messageGenerator, ArticleDAO articleDAO) {
        this.messageGenerator = messageGenerator;
        this.articleDAO = articleDAO;
    }

    public Optional<Long> recordSale(long waiterId, Map<Article, Integer> itemsByQuantity) {
        if (itemsByQuantity == null || itemsByQuantity.isEmpty()) {
            messageGenerator.warning("Empty Sale", "Cannot complete a sale with no items.");
            return Optional.empty();
        }

        double totalAmount = 0.0;
        for (Map.Entry<Article, Integer> entry : itemsByQuantity.entrySet()) {
            Article article = entry.getKey();
            int qty = entry.getValue();
            if (article == null || qty <= 0) {
                messageGenerator.warning("Invalid Item", "Each sale item must have a positive quantity.");
                return Optional.empty();
            }
            totalAmount += article.getPrice() * qty;
        }

        String insertSaleSql = "INSERT INTO sales (waiter_id, total_amount) VALUES (?, ?)";
        String insertItemSql = "INSERT INTO sale_items (sale_id, article_id, quantity, unit_price) VALUES (?, ?, ?, ?)";
        String deductStockSql = "UPDATE articles SET stock_qty = stock_qty - ? "
                + "WHERE id = ? AND stock_qty >= ?";

        try (Connection conn = DatabaseConfig.getConnection()) {
            conn.setAutoCommit(false);
            try {
                long saleId;
                try (PreparedStatement saleStmt = conn.prepareStatement(insertSaleSql, Statement.RETURN_GENERATED_KEYS)) {
                    saleStmt.setLong(1, waiterId);
                    saleStmt.setDouble(2, totalAmount);
                    saleStmt.executeUpdate();
                    try (ResultSet keys = saleStmt.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Failed to retrieve generated sale ID.");
                        }
                        saleId = keys.getLong(1);
                    }
                }

                try (PreparedStatement itemStmt = conn.prepareStatement(insertItemSql);
                     PreparedStatement stockStmt = conn.prepareStatement(deductStockSql)) {
                    for (Map.Entry<Article, Integer> entry : itemsByQuantity.entrySet()) {
                        Article article = entry.getKey();
                        int qty = entry.getValue();

                        stockStmt.setInt(1, qty);
                        stockStmt.setLong(2, article.getId());
                        stockStmt.setInt(3, qty);
                        int updatedRows = stockStmt.executeUpdate();
                        if (updatedRows == 0) {
                            throw new SQLException("Insufficient stock for '" + article.getName() + "'.");
                        }

                        itemStmt.setLong(1, saleId);
                        itemStmt.setLong(2, article.getId());
                        itemStmt.setInt(3, qty);
                        itemStmt.setDouble(4, article.getPrice());
                        itemStmt.addBatch();
                    }
                    itemStmt.executeBatch();
                }

                conn.commit();

                for (Article article : itemsByQuantity.keySet()) {
                    articleDAO.findById(article.getId()).ifPresent(messageGenerator::stockUpdated);
                }

                return Optional.of(saleId);
            } catch (SQLException ex) {
                conn.rollback();
                messageGenerator.error("Sale Failed", "Transaction rolled back: " + ex.getMessage(), ex);
                return Optional.empty();
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Could not connect to database for sale.", e);
            return Optional.empty();
        }
    }
}