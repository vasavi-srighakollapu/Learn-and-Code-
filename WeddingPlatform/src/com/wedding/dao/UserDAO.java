package com.wedding.dao;

import com.wedding.exception.DataAccessException;
import com.wedding.model.Role;
import com.wedding.model.User;
import com.wedding.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public class UserDAO {
    private static final String SELECT_COLUMNS =
            "SELECT user_id, username, password_hash, salt, role, created_at FROM users ";

    public int createUser(User user) {
        String sql = "INSERT INTO users (username, password_hash, salt, role) VALUES (?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getSalt());
            ps.setString(4, user.getRole().name());
            ps.executeUpdate();
            int id = extractGeneratedId(ps, "user");
            user.setUserId(id);
            return id;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create user.", e);
        }
    }

    public Optional<User> findByUsername(String username) {
        String sql = SELECT_COLUMNS + "WHERE username = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            return fetchSingleUser(ps);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find user by username.", e);
        }
    }

    public Optional<User> findById(int userId) {
        String sql = SELECT_COLUMNS + "WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            return fetchSingleUser(ps);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find user by ID.", e);
        }
    }

    private Optional<User> fetchSingleUser(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
        }
    }

    private int extractGeneratedId(PreparedStatement ps, String entityName) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new DataAccessException("Creating " + entityName + " failed, no ID obtained.");
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getInt("user_id"));
        user.setUsername(rs.getString("username"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setSalt(rs.getString("salt"));
        user.setRole(Role.valueOf(rs.getString("role")));
        user.setCreatedAt(rs.getTimestamp("created_at"));
        return user;
    }
}
