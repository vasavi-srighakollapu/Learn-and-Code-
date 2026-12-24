package com.wedding.dao;

import com.wedding.model.*;
import com.wedding.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class QuotationDAO {

    public int createQuotation(Quotation q) throws SQLException {
        String sql = "INSERT INTO quotations (conversation_id, vendor_id, pricing_type, rate_or_amount, total_amount, inclusions, valid_until, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, q.getConversationId());
            ps.setInt(2, q.getVendorId());
            ps.setString(3, q.getPricingType().name());
            ps.setBigDecimal(4, q.getRateOrAmount());
            ps.setBigDecimal(5, q.getTotalAmount());
            ps.setString(6, q.getInclusions());
            ps.setDate(7, q.getValidUntil());
            ps.setString(8, QuotationStatus.PENDING.name());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    q.setQuotationId(id);
                    return id;
                }
            }
        }
        throw new SQLException("Creating quotation failed, no ID obtained.");
    }

    public Quotation findByConversationId(int conversationId) throws SQLException {
        String sql = baseSelectSql() + " WHERE q.conversation_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public Quotation findById(int quotationId) throws SQLException {
        String sql = baseSelectSql() + " WHERE q.quotation_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, quotationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public List<Quotation> findByWeddingId(int weddingId) throws SQLException {
        String sql = baseSelectSql() + " WHERE c.wedding_id = ? ORDER BY q.created_at DESC";
        List<Quotation> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, weddingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public List<Quotation> findByVendorId(int vendorId) throws SQLException {
        String sql = baseSelectSql() + " WHERE q.vendor_id = ? ORDER BY q.created_at DESC";
        List<Quotation> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public void updateStatus(Connection conn, int quotationId, QuotationStatus status) throws SQLException {
        String sql = "UPDATE quotations SET status = ? WHERE quotation_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, quotationId);
            ps.executeUpdate();
        }
    }

    public void updateStatus(int quotationId, QuotationStatus status) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            updateStatus(conn, quotationId, status);
        }
    }

    private String baseSelectSql() {
        return "SELECT q.*, v.business_name AS vendor_name, v.category AS vendor_category, "
             + "c.service_category AS requested_category, c.event_id, e.event_name, c.wedding_id, w.family_name "
             + "FROM quotations q "
             + "JOIN conversations c ON q.conversation_id = c.conversation_id "
             + "JOIN vendors v ON q.vendor_id = v.vendor_id "
             + "JOIN events e ON c.event_id = e.event_id "
             + "JOIN weddings w ON c.wedding_id = w.wedding_id";
    }

    private Quotation mapRow(ResultSet rs) throws SQLException {
        Quotation q = new Quotation();
        q.setQuotationId(rs.getInt("quotation_id"));
        q.setConversationId(rs.getInt("conversation_id"));
        q.setVendorId(rs.getInt("vendor_id"));
        q.setPricingType(PricingType.valueOf(rs.getString("pricing_type")));
        q.setRateOrAmount(rs.getBigDecimal("rate_or_amount"));
        q.setTotalAmount(rs.getBigDecimal("total_amount"));
        q.setInclusions(rs.getString("inclusions"));
        q.setValidUntil(rs.getDate("valid_until"));
        q.setStatus(QuotationStatus.valueOf(rs.getString("status")));
        q.setCreatedAt(rs.getTimestamp("created_at"));
        q.setVendorName(rs.getString("vendor_name"));
        q.setVendorCategory(VendorCategory.valueOf(rs.getString("vendor_category")));
        q.setRequestedCategory(VendorCategory.valueOf(rs.getString("requested_category")));
        q.setEventId(rs.getInt("event_id"));
        q.setEventName(rs.getString("event_name"));
        q.setWeddingId(rs.getInt("wedding_id"));
        q.setFamilyName(rs.getString("family_name"));
        return q;
    }
}
