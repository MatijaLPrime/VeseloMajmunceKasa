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
import org.example.mvc.model.Category;
import org.example.observer.MessageGenerator;

public class CategoryDAO {
    private final MessageGenerator messageGenerator;

    public CategoryDAO(MessageGenerator messageGenerator) {
        this.messageGenerator = messageGenerator;
    }

    public List<Category> findAllActive() {
        String sql = "SELECT id, name, active FROM categories WHERE active = 1 ORDER BY name ASC";
        List<Category> categories = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                categories.add(mapRow(rs));
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to load categories.", e);
        }
        return categories;
    }

    public Optional<Category> findById(long id) {
        String sql = "SELECT id, name, active FROM categories WHERE id = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to find category by ID.", e);
        }
        return Optional.empty();
    }

    public Optional<Category> insert(String name) {
        if (name == null || name.isBlank()) {
            messageGenerator.warning("Validation", "Category name cannot be empty.");
            return Optional.empty();
        }

        String trimmed = name.trim();
        String sql = "INSERT INTO categories (name, active) VALUES (?, 1)";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, trimmed);
            int affected = stmt.executeUpdate();
            if (affected == 0) {
                return Optional.empty();
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    messageGenerator.info("Category Added", "Added category '" + trimmed + "'.");
                    return Optional.of(new Category(id, trimmed, true));
                }
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to add category '" + trimmed + "'.", e);
        }
        return Optional.empty();
    }

    private Category mapRow(ResultSet rs) throws SQLException {
        return new Category(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getInt("active") == 1
        );
    }
}