package org.example.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.example.config.DatabaseConfig;
import org.example.mvc.model.Article;
import org.example.mvc.model.PresekReport;
import org.example.mvc.model.PresekReport.ArticleRow;
import org.example.mvc.model.PresekReport.Filter;
import org.example.mvc.model.PresekReport.PeriodMode;
import org.example.mvc.model.PresekReport.WaiterRow;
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

    public PresekReport getPresekReport(Filter filter) {
        Filter effective = filter != null
                ? filter
                : new Filter(PeriodMode.DAILY, null, null, null);

        String periodExpr = periodExpression("s.created_at", effective.getPeriodMode());
        boolean hasPeriod = effective.getPeriodMode() != PeriodMode.ALL_TIME
                && effective.getPeriodValue() != null
                && !effective.getPeriodValue().isBlank();
        String periodValue = hasPeriod ? effective.getPeriodValue().trim() : null;
        Long waiterId = effective.getWaiterId();
        Long articleId = effective.getArticleId();

        List<ArticleRow> byArticle = new ArrayList<>();
        List<WaiterRow> byWaiter = new ArrayList<>();
        int receiptCount = 0;
        int itemsSold = 0;
        double totalRevenue = 0.0;

        StringBuilder whereSales = new StringBuilder(" WHERE 1=1");
        List<Object> salesParams = new ArrayList<>();
        if (hasPeriod) {
            whereSales.append(" AND ").append(periodExpr).append(" = ?");
            salesParams.add(periodValue);
        }
        if (waiterId != null) {
            whereSales.append(" AND s.waiter_id = ?");
            salesParams.add(waiterId);
        }
        if (articleId != null) {
            whereSales.append(" AND EXISTS (SELECT 1 FROM sale_items si WHERE si.sale_id = s.id AND si.article_id = ?)");
            salesParams.add(articleId);
        }

        String totalsSql = articleId == null
                ? "SELECT COUNT(DISTINCT s.id) AS receipt_count, "
                + "COALESCE(SUM(s.total_amount), 0.0) AS revenue, "
                + "COALESCE((SELECT SUM(si.quantity) FROM sale_items si JOIN sales s2 ON s2.id = si.sale_id "
                + whereSales.toString().replace("s.created_at", "s2.created_at").replace("s.waiter_id", "s2.waiter_id").replace("s.id", "s2.id")
                + "), 0) AS items_sold "
                + "FROM sales s" + whereSales
                : "SELECT COUNT(DISTINCT s.id) AS receipt_count, "
                + "COALESCE(SUM(si.quantity * si.unit_price), 0.0) AS revenue, "
                + "COALESCE(SUM(si.quantity), 0) AS items_sold "
                + "FROM sales s "
                + "JOIN sale_items si ON si.sale_id = s.id "
                + whereSales + " AND si.article_id = ?";

        String articleSql = "SELECT a.id, a.name, "
                + "COALESCE(SUM(si.quantity), 0) AS qty_sold, "
                + "COALESCE(SUM(si.quantity * si.unit_price), 0.0) AS revenue, "
                + "COUNT(DISTINCT s.id) AS receipt_count "
                + "FROM sale_items si "
                + "JOIN sales s ON s.id = si.sale_id "
                + "JOIN articles a ON a.id = si.article_id "
                + "WHERE 1=1"
                + (hasPeriod ? " AND " + periodExpr + " = ?" : "")
                + (waiterId != null ? " AND s.waiter_id = ?" : "")
                + (articleId != null ? " AND si.article_id = ?" : "")
                + " GROUP BY a.id, a.name "
                + "ORDER BY revenue DESC, a.name ASC";

        String waiterSql = articleId == null
                ? "SELECT u.id, u.username, "
                + "COUNT(DISTINCT s.id) AS receipt_count, "
                + "COALESCE(SUM(s.total_amount), 0.0) AS revenue "
                + "FROM sales s "
                + "JOIN users u ON u.id = s.waiter_id "
                + "WHERE 1=1"
                + (hasPeriod ? " AND " + periodExpr + " = ?" : "")
                + (waiterId != null ? " AND s.waiter_id = ?" : "")
                + " GROUP BY u.id, u.username "
                + "ORDER BY revenue DESC, u.username ASC"
                : "SELECT u.id, u.username, "
                + "COUNT(DISTINCT s.id) AS receipt_count, "
                + "COALESCE(SUM(si.quantity * si.unit_price), 0.0) AS revenue "
                + "FROM sales s "
                + "JOIN users u ON u.id = s.waiter_id "
                + "JOIN sale_items si ON si.sale_id = s.id AND si.article_id = ? "
                + "WHERE 1=1"
                + (hasPeriod ? " AND " + periodExpr + " = ?" : "")
                + (waiterId != null ? " AND s.waiter_id = ?" : "")
                + " GROUP BY u.id, u.username "
                + "ORDER BY revenue DESC, u.username ASC";

        try (Connection conn = DatabaseConfig.getConnection()) {
            try (PreparedStatement stmt = conn.prepareStatement(totalsSql)) {
                int idx = 1;
                if (articleId == null) {
                    for (Object p : salesParams) {
                        stmt.setObject(idx++, p);
                    }
                    for (Object p : salesParams) {
                        stmt.setObject(idx++, p);
                    }
                } else {
                    for (Object p : salesParams) {
                        stmt.setObject(idx++, p);
                    }
                    stmt.setLong(idx++, articleId);
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        receiptCount = rs.getInt("receipt_count");
                        totalRevenue = rs.getDouble("revenue");
                        itemsSold = rs.getInt("items_sold");
                    }
                }
            }

            try (PreparedStatement stmt = conn.prepareStatement(articleSql)) {
                int idx = 1;
                if (hasPeriod) {
                    stmt.setString(idx++, periodValue);
                }
                if (waiterId != null) {
                    stmt.setLong(idx++, waiterId);
                }
                if (articleId != null) {
                    stmt.setLong(idx++, articleId);
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        byArticle.add(new ArticleRow(
                                rs.getLong("id"),
                                rs.getString("name"),
                                rs.getInt("qty_sold"),
                                rs.getDouble("revenue"),
                                rs.getInt("receipt_count")
                        ));
                    }
                }
            }

            try (PreparedStatement stmt = conn.prepareStatement(waiterSql)) {
                int idx = 1;
                if (articleId != null) {
                    stmt.setLong(idx++, articleId);
                }
                if (hasPeriod) {
                    stmt.setString(idx++, periodValue);
                }
                if (waiterId != null) {
                    stmt.setLong(idx++, waiterId);
                }
                try (ResultSet rs = stmt.executeQuery()) {
                    while (rs.next()) {
                        byWaiter.add(new WaiterRow(
                                rs.getLong("id"),
                                rs.getString("username"),
                                rs.getInt("receipt_count"),
                                rs.getDouble("revenue")
                        ));
                    }
                }
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to generate presek report.", e);
        }

        return new PresekReport(effective, receiptCount, itemsSold, totalRevenue, byArticle, byWaiter);
    }

    private String periodExpression(String column, PeriodMode mode) {
        switch (mode) {
            case DAILY:
                return "strftime('%Y-%m-%d', " + column + ")";
            case MONTHLY:
                return "strftime('%Y-%m', " + column + ")";
            case YEARLY:
                return "strftime('%Y', " + column + ")";
            case ALL_TIME:
            default:
                return "1";
        }
    }
}