package com.wedding.dao;

import com.wedding.exception.DataAccessException;
import com.wedding.model.PricingType;
import com.wedding.model.Quotation;
import com.wedding.model.QuotationStatus;
import com.wedding.model.VendorCategory;
import com.wedding.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class QuotationDAO {

    public int createQuotation(Quotation quotation) {
        String sql = "INSERT INTO quotations (conversation_id, vendor_id, pricing_type, rate_or_amount, total_amount, inclusions, valid_until, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, quotation.getConversationId());
            ps.setInt(2, quotation.getVendorId());
            ps.setString(3, quotation.getPricingType().name());
            ps.setBigDecimal(4, quotation.getRateOrAmount());
            ps.setBigDecimal(5, quotation.getTotalAmount());
            ps.setString(6, quotation.getInclusions());
            ps.setDate(7, quotation.getValidUntil());
            ps.setString(8, QuotationStatus.PENDING.name());
            ps.executeUpdate();
            int id = extractGeneratedId(ps);
            quotation.setQuotationId(id);
            return id;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create quotation.", e);
        }
    }

    public Optional<Quotation> findByConversationId(int conversationId) {
        return findSingle(baseSelectSql() + " WHERE q.conversation_id = ?", conversationId);
    }

    public Optional<Quotation> findById(int quotationId) {
        return findSingle(baseSelectSql() + " WHERE q.quotation_id = ?", quotationId);
    }

    public List<Quotation> findByWeddingId(int weddingId) {
        return queryList(baseSelectSql() + " WHERE c.wedding_id = ? ORDER BY q.created_at DESC", weddingId);
    }

    public List<Quotation> findByVendorId(int vendorId) {
        return queryList(baseSelectSql() + " WHERE q.vendor_id = ? ORDER BY q.created_at DESC", vendorId);
    }

    public void updateStatus(int quotationId, QuotationStatus status) {
        try (Connection conn = DBConnection.getConnection()) {
            updateStatus(conn, quotationId, status);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update quotation status.", e);
        }
    }

    public void updateStatus(Connection conn, int quotationId, QuotationStatus status) {
        String sql = "UPDATE quotations SET status = ? WHERE quotation_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, quotationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update quotation status.", e);
        }
    }

    private Optional<Quotation> findSingle(String sql, int id) {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load quotation.", e);
        }
    }

    private List<Quotation> queryList(String sql, int id) {
        List<Quotation> quotations = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    quotations.add(mapRow(rs));
                }
            }
            return quotations;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load quotations.", e);
        }
    }

    private int extractGeneratedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new DataAccessException("Creating quotation failed, no ID obtained.");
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
        Quotation quotation = new Quotation();
        quotation.setQuotationId(rs.getInt("quotation_id"));
        quotation.setConversationId(rs.getInt("conversation_id"));
        quotation.setVendorId(rs.getInt("vendor_id"));
        quotation.setPricingType(PricingType.valueOf(rs.getString("pricing_type")));
        quotation.setRateOrAmount(rs.getBigDecimal("rate_or_amount"));
        quotation.setTotalAmount(rs.getBigDecimal("total_amount"));
        quotation.setInclusions(rs.getString("inclusions"));
        quotation.setValidUntil(rs.getDate("valid_until"));
        quotation.setStatus(QuotationStatus.valueOf(rs.getString("status")));
        quotation.setCreatedAt(rs.getTimestamp("created_at"));
        quotation.setVendorName(rs.getString("vendor_name"));
        quotation.setVendorCategory(VendorCategory.valueOf(rs.getString("vendor_category")));
        quotation.setRequestedCategory(VendorCategory.valueOf(rs.getString("requested_category")));
        quotation.setEventId(rs.getInt("event_id"));
        quotation.setEventName(rs.getString("event_name"));
        quotation.setWeddingId(rs.getInt("wedding_id"));
        quotation.setFamilyName(rs.getString("family_name"));
        return quotation;
    }
}
