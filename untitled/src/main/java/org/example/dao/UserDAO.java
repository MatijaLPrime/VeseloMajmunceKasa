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
import org.example.mvc.model.AdminUser;
import org.example.mvc.model.Role;
import org.example.mvc.model.User;
import org.example.mvc.model.WaiterUser;
import org.example.observer.MessageGenerator;
import org.mindrot.jbcrypt.BCrypt;

public class UserDAO {
    private final MessageGenerator messageGenerator;

    public UserDAO(MessageGenerator messageGenerator) {
        this.messageGenerator = messageGenerator;
    }

    public List<User> findAllUsers() {
        String sql = "SELECT id, username, password_hash, role, active FROM users ORDER BY username ASC";
        List<User> users = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                users.add(mapRow(rs));
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to load users.", e);
        }
        return users;
    }

    public Optional<User> authenticate(String username, String plainPassword) {
        String sql = "SELECT id, username, password_hash, role, active FROM users WHERE username = ? AND active = 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username.trim());
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                String storedHash = rs.getString("password_hash");
                if (plainPassword == null || !BCrypt.checkpw(plainPassword, storedHash)) {
                    return Optional.empty();
                }
                return Optional.of(mapRow(rs));
            }
        } catch (SQLException e) {
            messageGenerator.error("Auth Error", "Failed to verify login for user '" + username + "'.", e);
            return Optional.empty();
        }
    }

    public Optional<User> authenticateByPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.isBlank()) {
            return Optional.empty();
        }
        String sql = "SELECT id, username, password_hash, role, active FROM users WHERE active = 1";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                String storedHash = rs.getString("password_hash");
                if (BCrypt.checkpw(plainPassword, storedHash)) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            messageGenerator.error("Auth Error", "Failed to verify login.", e);
            return Optional.empty();
        }
    }

    public boolean isPasswordInUse(String plainPassword) {
        return authenticateByPassword(plainPassword).isPresent();
    }

    public Optional<User> createUser(String username, String plainPassword, Role role) {
        if (isPasswordInUse(plainPassword)) {
            messageGenerator.warning(
                    "Duplicate Password",
                    "Another active user already uses this password/PIN. Choose a unique one."
            );
            return Optional.empty();
        }

        String sql = "INSERT INTO users (username, password_hash, role, active) VALUES (?, ?, ?, 1)";
        String hashed = BCrypt.hashpw(plainPassword, BCrypt.gensalt(10));
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setString(1, username.trim());
            stmt.setString(2, hashed);
            stmt.setString(3, role.name());

            int affected = stmt.executeUpdate();
            if (affected == 0) {
                return Optional.empty();
            }
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    return Optional.of(buildUser(id, username.trim(), role, true));
                }
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to create user '" + username + "'.", e);
        }
        return Optional.empty();
    }

    private User mapRow(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        String username = rs.getString("username");
        Role role = Role.valueOf(rs.getString("role"));
        boolean active = rs.getInt("active") == 1;
        return buildUser(id, username, role, active);
    }

    private User buildUser(long id, String username, Role role, boolean active) {
        if (role == Role.ADMIN) {
            return new AdminUser(id, username, active);
        }
        return new WaiterUser(id, username, active);
    }
}