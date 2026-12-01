package com.campusgrid.dao;

import com.campusgrid.db.DatabaseManager;
import com.campusgrid.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class AuthDAO {
    private final Connection conn;

    public AuthDAO() {
        this.conn = DatabaseManager.getInstance().getConnection();
    }

    public Optional<User> authenticate(String username, String plainPassword) throws SQLException {
        String hashedInput = DatabaseManager.hashPassword(plainPassword);
        String sql = "SELECT user_id, username, role FROM users WHERE username = ? AND password_hash = ?";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, hashedInput);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new User(
                        rs.getInt("user_id"),
                        rs.getString("username"),
                        rs.getString("role")
                    ));
                }
            }
        }
        return Optional.empty();
    }
}