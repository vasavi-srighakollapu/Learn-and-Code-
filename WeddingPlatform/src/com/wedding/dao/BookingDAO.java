package com.wedding.dao;

import com.wedding.exception.DataAccessException;
import com.wedding.model.Booking;
import com.wedding.model.VendorCategory;
import com.wedding.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class BookingDAO {

    public int createBooking(Connection conn, Booking booking) {
        String sql = "INSERT INTO bookings (quotation_id, event_id, vendor_id, wedding_id, amount) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, booking.getQuotationId());
            ps.setInt(2, booking.getEventId());
            ps.setInt(3, booking.getVendorId());
            ps.setInt(4, booking.getWeddingId());
            ps.setBigDecimal(5, booking.getAmount());
            ps.executeUpdate();
            int id = extractGeneratedId(ps);
            booking.setBookingId(id);
            return id;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create booking.", e);
        }
    }

    public List<Booking> findByWeddingId(int weddingId) {
        return queryList(baseSelectSql() + " WHERE b.wedding_id = ? ORDER BY e.event_date ASC, b.booked_at DESC", weddingId);
    }

    public List<Booking> findByVendorId(int vendorId) {
        return queryList(baseSelectSql() + " WHERE b.vendor_id = ? ORDER BY e.event_date ASC, b.booked_at DESC", vendorId);
    }

    private List<Booking> queryList(String sql, int id) {
        List<Booking> bookings = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    bookings.add(mapRow(rs));
                }
            }
            return bookings;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load bookings.", e);
        }
    }

    private String baseSelectSql() {
        return "SELECT b.*, v.business_name AS vendor_name, v.category, w.family_name, e.event_name, e.event_date "
             + "FROM bookings b "
             + "JOIN vendors v ON b.vendor_id = v.vendor_id "
             + "JOIN weddings w ON b.wedding_id = w.wedding_id "
             + "JOIN events e ON b.event_id = e.event_id";
    }

    private int extractGeneratedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new DataAccessException("Creating booking failed, no ID obtained.");
    }

    private Booking mapRow(ResultSet rs) throws SQLException {
        Booking booking = new Booking();
        booking.setBookingId(rs.getInt("booking_id"));
        booking.setQuotationId(rs.getInt("quotation_id"));
        booking.setEventId(rs.getInt("event_id"));
        booking.setVendorId(rs.getInt("vendor_id"));
        booking.setWeddingId(rs.getInt("wedding_id"));
        booking.setAmount(rs.getBigDecimal("amount"));
        booking.setBookedAt(rs.getTimestamp("booked_at"));
        booking.setVendorName(rs.getString("vendor_name"));
        booking.setCategory(VendorCategory.valueOf(rs.getString("category")));
        booking.setFamilyName(rs.getString("family_name"));
        booking.setEventName(rs.getString("event_name"));
        booking.setEventDate(rs.getDate("event_date"));
        return booking;
    }
}
