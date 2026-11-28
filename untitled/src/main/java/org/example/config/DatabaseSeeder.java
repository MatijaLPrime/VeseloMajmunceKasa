package org.example.config;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.example.mvc.model.Role;
import org.example.observer.MessageGenerator;
import org.mindrot.jbcrypt.BCrypt;

public class DatabaseSeeder {
    private final MessageGenerator messageGenerator;

    public DatabaseSeeder(MessageGenerator messageGenerator) {
        this.messageGenerator = messageGenerator;
    }

    public void seedAdminIfEmpty() {
        try (Connection conn = DatabaseConfig.getConnection()) {
            String countSql = "SELECT COUNT(*) FROM users";
            try (PreparedStatement countStmt = conn.prepareStatement(countSql);
                 ResultSet rs = countStmt.executeQuery()) {
                if (rs.next() && rs.getInt(1) > 0) {
                    return;
                }
            }

            String insertUserSql = "INSERT INTO users (username, password_hash, role, active) VALUES (?, ?, ?, 1)";
            String hashedPassword = BCrypt.hashpw("admin123", BCrypt.gensalt(10));
            try (PreparedStatement insertStmt = conn.prepareStatement(insertUserSql)) {
                insertStmt.setString(1, "admin");
                insertStmt.setString(2, hashedPassword);
                insertStmt.setString(3, Role.ADMIN.name());
                insertStmt.executeUpdate();
                messageGenerator.info(
                        "Admin Seeded",
                        "Created initial admin account 'admin' (change password after setup)."
                );
            }
        } catch (SQLException e) {
            messageGenerator.error("Seed Error", "Failed while seeding initial admin user.", e);
        }
    }
}
