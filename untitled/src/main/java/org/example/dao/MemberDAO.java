package org.example.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import org.example.config.DatabaseConfig;
import org.example.mvc.model.Member;
import org.example.observer.MessageGenerator;

public class MemberDAO {
    private final MessageGenerator messageGenerator;

    public MemberDAO(MessageGenerator messageGenerator) {
        this.messageGenerator = messageGenerator;
    }

    public List<Member> findAll() {
        List<Member> members = new ArrayList<>();
        String sql = "SELECT id, name, role_label, active FROM members ORDER BY active DESC, name ASC";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                members.add(new Member(
                        rs.getLong("id"),
                        rs.getString("name"),
                        rs.getString("role_label"),
                        rs.getInt("active") == 1
                ));
            }
        } catch (SQLException e) {
            messageGenerator.error("Database Error", "Failed to load bar members.", e);
        }
        return members;
    }
}
