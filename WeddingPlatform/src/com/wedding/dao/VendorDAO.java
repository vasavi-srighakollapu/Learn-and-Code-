package com.wedding.dao;

import com.wedding.exception.DataAccessException;
import com.wedding.model.Vendor;
import com.wedding.model.VendorCategory;
import com.wedding.util.DBConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VendorDAO {
    private static final String SELECT_COLUMNS =
            "SELECT vendor_id, user_id, business_name, category, services_offered, "
            + "min_price, max_price, city_area, phone, email FROM vendors ";

    public int createVendor(Vendor vendor) {
        String sql = "INSERT INTO vendors (user_id, business_name, category, services_offered, min_price, max_price, city_area, phone, email) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, vendor.getUserId());
            bindMutableFields(ps, vendor, 2);
            ps.executeUpdate();
            int id = extractGeneratedId(ps);
            vendor.setVendorId(id);
            return id;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create vendor profile.", e);
        }
    }

    public void updateVendor(Vendor vendor) {
        String sql = "UPDATE vendors SET business_name = ?, category = ?, services_offered = ?, min_price = ?, "
                   + "max_price = ?, city_area = ?, phone = ?, email = ? WHERE vendor_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindMutableFields(ps, vendor, 1);
            ps.setInt(9, vendor.getVendorId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update vendor profile.", e);
        }
    }

    public Optional<Vendor> findByUserId(int userId) {
        return findSingleByInt(SELECT_COLUMNS + "WHERE user_id = ?", userId);
    }

    public Optional<Vendor> findById(int vendorId) {
        return findSingleByInt(SELECT_COLUMNS + "WHERE vendor_id = ?", vendorId);
    }

    public List<Vendor> findByCategory(VendorCategory category) {
        String sql = SELECT_COLUMNS + "WHERE category = ? ORDER BY business_name ASC";
        List<Vendor> vendors = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    vendors.add(mapRow(rs));
                }
            }
            return vendors;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load vendors for category " + category + ".", e);
        }
    }

    public List<Vendor> findAvailableByCategoryAndDate(VendorCategory category, Date eventDate) {
        String sql = "SELECT v.vendor_id, v.user_id, v.business_name, v.category, v.services_offered, "
                   + "v.min_price, v.max_price, v.city_area, v.phone, v.email "
                   + "FROM vendors v "
                   + "WHERE v.category = ? "
                   + "AND NOT EXISTS ("
                   + "SELECT 1 FROM bookings b "
                   + "JOIN events e ON b.event_id = e.event_id "
                   + "WHERE b.vendor_id = v.vendor_id AND e.event_date = ?"
                   + ") "
                   + "ORDER BY v.business_name ASC";
        List<Vendor> vendors = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category.name());
            ps.setDate(2, eventDate);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    vendors.add(mapRow(rs));
                }
            }
            return vendors;
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Failed to load available vendors for category " + category + " on " + eventDate + ".", e);
        }
    }

    private Optional<Vendor> findSingleByInt(String sql, int id) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load vendor.", e);
        }
    }

    private void bindMutableFields(PreparedStatement ps, Vendor vendor, int startIndex) throws SQLException {
        ps.setString(startIndex, vendor.getBusinessName());
        ps.setString(startIndex + 1, vendor.getCategory().name());
        ps.setString(startIndex + 2, vendor.getServicesOffered());
        ps.setBigDecimal(startIndex + 3, vendor.getMinPrice());
        ps.setBigDecimal(startIndex + 4, vendor.getMaxPrice());
        ps.setString(startIndex + 5, vendor.getCityArea());
        ps.setString(startIndex + 6, vendor.getPhone());
        ps.setString(startIndex + 7, vendor.getEmail());
    }

    private int extractGeneratedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new DataAccessException("Creating vendor failed, no ID obtained.");
    }

    private Vendor mapRow(ResultSet rs) throws SQLException {
        Vendor vendor = new Vendor();
        vendor.setVendorId(rs.getInt("vendor_id"));
        vendor.setUserId(rs.getInt("user_id"));
        vendor.setBusinessName(rs.getString("business_name"));
        vendor.setCategory(VendorCategory.valueOf(rs.getString("category")));
        vendor.setServicesOffered(rs.getString("services_offered"));
        vendor.setMinPrice(rs.getBigDecimal("min_price"));
        vendor.setMaxPrice(rs.getBigDecimal("max_price"));
        vendor.setCityArea(rs.getString("city_area"));
        vendor.setPhone(rs.getString("phone"));
        vendor.setEmail(rs.getString("email"));
        return vendor;
    }
}
