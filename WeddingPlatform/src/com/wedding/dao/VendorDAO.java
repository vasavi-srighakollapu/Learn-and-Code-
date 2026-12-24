package com.wedding.dao;

import com.wedding.model.Vendor;
import com.wedding.model.VendorCategory;
import com.wedding.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class VendorDAO {

    public int createVendor(Vendor vendor) throws SQLException {
        String sql = "INSERT INTO vendors (user_id, business_name, category, services_offered, min_price, max_price, city_area, phone, email) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, vendor.getUserId());
            ps.setString(2, vendor.getBusinessName());
            ps.setString(3, vendor.getCategory().name());
            ps.setString(4, vendor.getServicesOffered());
            ps.setBigDecimal(5, vendor.getMinPrice());
            ps.setBigDecimal(6, vendor.getMaxPrice());
            ps.setString(7, vendor.getCityArea());
            ps.setString(8, vendor.getPhone());
            ps.setString(9, vendor.getEmail());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    vendor.setVendorId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Creating vendor failed, no ID obtained.");
    }

    public void updateVendor(Vendor vendor) throws SQLException {
        String sql = "UPDATE vendors SET business_name = ?, category = ?, services_offered = ?, min_price = ?, "
                   + "max_price = ?, city_area = ?, phone = ?, email = ? WHERE vendor_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, vendor.getBusinessName());
            ps.setString(2, vendor.getCategory().name());
            ps.setString(3, vendor.getServicesOffered());
            ps.setBigDecimal(4, vendor.getMinPrice());
            ps.setBigDecimal(5, vendor.getMaxPrice());
            ps.setString(6, vendor.getCityArea());
            ps.setString(7, vendor.getPhone());
            ps.setString(8, vendor.getEmail());
            ps.setInt(9, vendor.getVendorId());
            ps.executeUpdate();
        }
    }

    public Vendor findByUserId(int userId) throws SQLException {
        String sql = "SELECT vendor_id, user_id, business_name, category, services_offered, min_price, max_price, city_area, phone, email "
                   + "FROM vendors WHERE user_id = ?";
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

    public Vendor findById(int vendorId) throws SQLException {
        String sql = "SELECT vendor_id, user_id, business_name, category, services_offered, min_price, max_price, city_area, phone, email "
                   + "FROM vendors WHERE vendor_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<Vendor> findByCategory(VendorCategory category) throws SQLException {
        String sql = "SELECT vendor_id, user_id, business_name, category, services_offered, min_price, max_price, city_area, phone, email "
                   + "FROM vendors WHERE category = ? ORDER BY business_name ASC";
        List<Vendor> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private Vendor mapRow(ResultSet rs) throws SQLException {
        Vendor v = new Vendor();
        v.setVendorId(rs.getInt("vendor_id"));
        v.setUserId(rs.getInt("user_id"));
        v.setBusinessName(rs.getString("business_name"));
        v.setCategory(VendorCategory.valueOf(rs.getString("category")));
        v.setServicesOffered(rs.getString("services_offered"));
        v.setMinPrice(rs.getBigDecimal("min_price"));
        v.setMaxPrice(rs.getBigDecimal("max_price"));
        v.setCityArea(rs.getString("city_area"));
        v.setPhone(rs.getString("phone"));
        v.setEmail(rs.getString("email"));
        return v;
    }
}
