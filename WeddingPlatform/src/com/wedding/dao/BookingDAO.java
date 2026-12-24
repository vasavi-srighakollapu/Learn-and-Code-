package com.wedding.dao;

import com.wedding.model.Booking;
import com.wedding.model.VendorCategory;
import com.wedding.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BookingDAO {

    public int createBooking(Connection conn, Booking b) throws SQLException {
        String sql = "INSERT INTO bookings (quotation_id, event_id, vendor_id, wedding_id, amount) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, b.getQuotationId());
            ps.setInt(2, b.getEventId());
            ps.setInt(3, b.getVendorId());
            ps.setInt(4, b.getWeddingId());
            ps.setBigDecimal(5, b.getAmount());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    b.setBookingId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Creating booking failed, no ID obtained.");
    }

    public List<Booking> findByWeddingId(int weddingId) throws SQLException {
        String sql = baseSelectSql() + " WHERE b.wedding_id = ? ORDER BY e.event_date ASC, b.booked_at DESC";
        return queryList(sql, weddingId);
    }

    public List<Booking> findByVendorId(int vendorId) throws SQLException {
        String sql = baseSelectSql() + " WHERE b.vendor_id = ? ORDER BY e.event_date ASC, b.booked_at DESC";
        return queryList(sql, vendorId);
    }

    private List<Booking> queryList(String sql, int id) throws SQLException {
        List<Booking> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    private String baseSelectSql() {
        return "SELECT b.*, v.business_name AS vendor_name, v.category, w.family_name, e.event_name, e.event_date "
             + "FROM bookings b "
             + "JOIN vendors v ON b.vendor_id = v.vendor_id "
             + "JOIN weddings w ON b.wedding_id = w.wedding_id "
             + "JOIN events e ON b.event_id = e.event_id";
    }

    private Booking mapRow(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setBookingId(rs.getInt("booking_id"));
        b.setQuotationId(rs.getInt("quotation_id"));
        b.setEventId(rs.getInt("event_id"));
        b.setVendorId(rs.getInt("vendor_id"));
        b.setWeddingId(rs.getInt("wedding_id"));
        b.setAmount(rs.getBigDecimal("amount"));
        b.setBookedAt(rs.getTimestamp("booked_at"));
        b.setVendorName(rs.getString("vendor_name"));
        b.setCategory(VendorCategory.valueOf(rs.getString("category")));
        b.setFamilyName(rs.getString("family_name"));
        b.setEventName(rs.getString("event_name"));
        b.setEventDate(rs.getDate("event_date"));
        return b;
    }
}
