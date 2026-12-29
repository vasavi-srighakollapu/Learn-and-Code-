package com.wedding.dao;

import com.wedding.exception.DataAccessException;
import com.wedding.model.WeddingFamily;
import com.wedding.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

public class WeddingDAO {
    private static final String SELECT_COLUMNS =
            "SELECT wedding_id, user_id, family_name, wedding_date, place, location, guest_count, total_budget "
            + "FROM weddings ";

    public int createWedding(WeddingFamily wedding) {
        String sql = "INSERT INTO weddings (user_id, family_name, wedding_date, place, location, guest_count, total_budget) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, wedding.getUserId());
            bindMutableFields(ps, wedding, 2);
            ps.executeUpdate();
            int id = extractGeneratedId(ps);
            wedding.setWeddingId(id);
            return id;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create wedding.", e);
        }
    }

    public void updateWedding(WeddingFamily wedding) {
        String sql = "UPDATE weddings SET family_name = ?, wedding_date = ?, place = ?, location = ?, "
                   + "guest_count = ?, total_budget = ? WHERE wedding_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindMutableFields(ps, wedding, 1);
            ps.setInt(7, wedding.getWeddingId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update wedding.", e);
        }
    }

    public Optional<WeddingFamily> findByUserId(int userId) {
        return findSingleByInt(SELECT_COLUMNS + "WHERE user_id = ?", userId);
    }

    public Optional<WeddingFamily> findById(int weddingId) {
        return findSingleByInt(SELECT_COLUMNS + "WHERE wedding_id = ?", weddingId);
    }

    private Optional<WeddingFamily> findSingleByInt(String sql, int id) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load wedding details.", e);
        }
    }

    private void bindMutableFields(PreparedStatement ps, WeddingFamily wedding, int startIndex) throws SQLException {
        ps.setString(startIndex, wedding.getFamilyName());
        ps.setDate(startIndex + 1, wedding.getWeddingDate());
        ps.setString(startIndex + 2, wedding.getPlace());
        ps.setString(startIndex + 3, wedding.getLocation());
        ps.setInt(startIndex + 4, wedding.getGuestCount());
        ps.setBigDecimal(startIndex + 5, wedding.getTotalBudget());
    }

    private int extractGeneratedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new DataAccessException("Creating wedding failed, no ID obtained.");
    }

    private WeddingFamily mapRow(ResultSet rs) throws SQLException {
        WeddingFamily wedding = new WeddingFamily();
        wedding.setWeddingId(rs.getInt("wedding_id"));
        wedding.setUserId(rs.getInt("user_id"));
        wedding.setFamilyName(rs.getString("family_name"));
        wedding.setWeddingDate(rs.getDate("wedding_date"));
        wedding.setPlace(rs.getString("place"));
        wedding.setLocation(rs.getString("location"));
        wedding.setGuestCount(rs.getInt("guest_count"));
        wedding.setTotalBudget(rs.getBigDecimal("total_budget"));
        return wedding;
    }
}
