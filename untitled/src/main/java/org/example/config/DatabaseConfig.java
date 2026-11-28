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
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

public class DatabaseConfig {
    private static final String DB_DIR = "data";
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
            conn.commit();
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to initialize SQLite database", e);
        }
    }

    private static void ensureDataDirectoryExists() {
        try {
            Path dir = Paths.get(DB_DIR);
            if (!Files.exists(dir)) {
                Files.createDirectories(dir);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not create database directory: " + DB_DIR, e);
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