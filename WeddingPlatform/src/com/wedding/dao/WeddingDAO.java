package com.wedding.dao;

import com.wedding.model.WeddingFamily;
import com.wedding.util.DBConnection;

import java.sql.*;

public class WeddingDAO {

    public int createWedding(WeddingFamily wedding) throws SQLException {
        String sql = "INSERT INTO weddings (user_id, family_name, wedding_date, place, location, guest_count, total_budget) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, wedding.getUserId());
            ps.setString(2, wedding.getFamilyName());
            ps.setDate(3, wedding.getWeddingDate());
            ps.setString(4, wedding.getPlace());
            ps.setString(5, wedding.getLocation());
            ps.setInt(6, wedding.getGuestCount());
            ps.setBigDecimal(7, wedding.getTotalBudget());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    wedding.setWeddingId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Creating wedding failed, no ID obtained.");
    }

    public void updateWedding(WeddingFamily wedding) throws SQLException {
        String sql = "UPDATE weddings SET family_name = ?, wedding_date = ?, place = ?, location = ?, "
                   + "guest_count = ?, total_budget = ? WHERE wedding_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, wedding.getFamilyName());
            ps.setDate(2, wedding.getWeddingDate());
            ps.setString(3, wedding.getPlace());
            ps.setString(4, wedding.getLocation());
            ps.setInt(5, wedding.getGuestCount());
            ps.setBigDecimal(6, wedding.getTotalBudget());
            ps.setInt(7, wedding.getWeddingId());
            ps.executeUpdate();
        }
    }

    public WeddingFamily findByUserId(int userId) throws SQLException {
        String sql = "SELECT wedding_id, user_id, family_name, wedding_date, place, location, guest_count, total_budget "
                   + "FROM weddings WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public WeddingFamily findById(int weddingId) throws SQLException {
        String sql = "SELECT wedding_id, user_id, family_name, wedding_date, place, location, guest_count, total_budget "
                   + "FROM weddings WHERE wedding_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, weddingId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    private WeddingFamily mapRow(ResultSet rs) throws SQLException {
        WeddingFamily w = new WeddingFamily();
        w.setWeddingId(rs.getInt("wedding_id"));
        w.setUserId(rs.getInt("user_id"));
        w.setFamilyName(rs.getString("family_name"));
        w.setWeddingDate(rs.getDate("wedding_date"));
        w.setPlace(rs.getString("place"));
        w.setLocation(rs.getString("location"));
        w.setGuestCount(rs.getInt("guest_count"));
        w.setTotalBudget(rs.getBigDecimal("total_budget"));
        return w;
    }
}
