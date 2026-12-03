package com.campusgrid.db;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

public class DatabaseManager {
    private static final String DB_URL = "jdbc:sqlite:campusgrid.db";
    private static DatabaseManager instance;
    private Connection connection;

    private DatabaseManager() {
        try {
            connection = DriverManager.getConnection(DB_URL);
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("PRAGMA foreign_keys = ON;");
                stmt.execute("PRAGMA journal_mode = WAL;");
            }
            initializeSchema();
            seedInitialDataIfEmpty();
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize CampusGrid database", e);
        }
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    public Connection getConnection() {
        return connection;
    }

    private void initializeSchema() throws SQLException {
        InputStream is = getClass().getResourceAsStream("/schema.sql");
        if (is == null) {
            throw new RuntimeException("schema.sql not found in resources!");
        }

        String sqlScript;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            sqlScript = reader.lines()
                    .filter(line -> !line.trim().startsWith("--"))
                    .collect(Collectors.joining("\n"));
        } catch (Exception e) {
            throw new RuntimeException("Error reading schema.sql", e);
        }

        String[] statements = sqlScript.split(";");
        try (Statement stmt = connection.createStatement()) {
            for (String rawSql : statements) {
                String cleanSql = rawSql.trim();
                if (!cleanSql.isEmpty()) {
                    stmt.execute(cleanSql);
                }
            }
        }
    }

    private void seedInitialDataIfEmpty() throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM users")) {
            if (rs.next() && rs.getInt(1) > 0) {
                return; // Already seeded
            }
        }

        connection.setAutoCommit(false);
        try {
            // Seed default users (Password for all: "admin123")
            String defaultHash = hashPassword("admin123");
            String userSql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?)";
            try (PreparedStatement ps = connection.prepareStatement(userSql)) {
                ps.setString(1, "admin");
                ps.setString(2, defaultHash);
                ps.setString(3, "ADMIN");
                ps.executeUpdate();

                ps.setString(1, "faculty1");
                ps.setString(2, defaultHash);
                ps.setString(3, "FACULTY");
                ps.executeUpdate();

                ps.setString(1, "tech1");
                ps.setString(2, defaultHash);
                ps.setString(3, "TECHNICIAN");
                ps.executeUpdate();
            }

            // Seed buildings, rooms, instructors, cohorts, courses, equipment
            try (Statement stmt = connection.createStatement()) {
                stmt.execute("INSERT INTO buildings (name) VALUES ('Science Block'), ('Engineering Wing');");
                stmt.execute("""
                    INSERT INTO rooms (building_id, name, type, capacity, has_smartboard) VALUES
                    (1, 'LH-101', 'LECTURE_HALL', 120, 1),
                    (1, 'LAB-204', 'LAB', 40, 1),
                    (2, 'LH-301', 'LECTURE_HALL', 80, 0);
                """);
                stmt.execute("""
                    INSERT INTO instructors (name, department) VALUES
                    ('Dr. Ayesha Khan', 'Computer Science'),
                    ('Prof. Tariq Mahmood', 'Electrical Engineering');
                """);
                stmt.execute("""
                    INSERT INTO cohorts (name, student_count) VALUES
                    ('BSCS-2024-A', 65),
                    ('BSEE-2024-B', 35);
                """);
                stmt.execute("""
                    INSERT INTO courses (title, type, department) VALUES
                    ('Database Systems', 'LECTURE', 'Computer Science'),
                    ('Digital Logic Lab', 'LAB', 'Electrical Engineering');
                """);
                stmt.execute("""
                    INSERT INTO equipment (name, type, quantity) VALUES
                    ('4K Portable Projector', 'AV', 5),
                    ('IoT Sensor Kit', 'HARDWARE', 15),
                    ('MATLAB Floating License', 'SOFTWARE_LICENSE', 20);
                """);
            }
            connection.commit();
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    public static String hashPassword(String plainText) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(plainText.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : encoded) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}