package org.example.config;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

public class DatabaseConfig {
    private static final String DB_DIR = "data";
    private static final String DRINK_IMAGES_DIR = "data/images/drinks";
    private static final String DB_URL = "jdbc:sqlite:data/bar_pos.db";
    private static final String SCHEMA_RESOURCE = "/schema.sql";

    private DatabaseConfig() {
    }

    public static Connection getConnection() throws SQLException {
        ensureDataDirectoryExists();
        Connection conn = DriverManager.getConnection(DB_URL);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public static void initializeDatabase() {
        String sql = loadSchemaFromClasspath();
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            conn.setAutoCommit(false);
            for (String statement : splitSqlStatements(sql)) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
            ensureArticleImageColumn(conn);
            conn.commit();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to initialize SQLite database", e);
        }
    }

    private static void ensureArticleImageColumn(Connection conn) throws SQLException {
        boolean hasImagePath = false;
        try (PreparedStatement ps = conn.prepareStatement("PRAGMA table_info(articles);");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                if ("image_path".equalsIgnoreCase(rs.getString("name"))) {
                    hasImagePath = true;
                    break;
                }
            }
        }
        if (!hasImagePath) {
            try (Statement st = conn.createStatement()) {
                st.execute("ALTER TABLE articles ADD COLUMN image_path TEXT;");
            }
        }
    }

    private static void ensureDataDirectoryExists() {
        try {
            Path dbDir = Paths.get(DB_DIR);
            if (!Files.exists(dbDir)) {
                Files.createDirectories(dbDir);
            }
            Path imagesDir = Paths.get(DRINK_IMAGES_DIR);
            if (!Files.exists(imagesDir)) {
                Files.createDirectories(imagesDir);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not create data/images directories", e);
        }
    }

    private static String loadSchemaFromClasspath() {
        InputStream in = DatabaseConfig.class.getResourceAsStream(SCHEMA_RESOURCE);
        if (in == null) {
            throw new IllegalStateException("Missing resource on classpath: " + SCHEMA_RESOURCE);
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            throw new IllegalStateException("Failed reading schema resource", e);
        }
    }

    private static String[] splitSqlStatements(String sql) {
        String withoutComments = sql.replaceAll("(?m)--.*$", "");
        return withoutComments.split(";");
    }
}
