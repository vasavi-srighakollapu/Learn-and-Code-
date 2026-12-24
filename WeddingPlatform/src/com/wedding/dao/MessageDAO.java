package com.wedding.dao;

import com.wedding.model.Conversation;
import com.wedding.model.Message;
import com.wedding.model.VendorCategory;
import com.wedding.util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MessageDAO {

    public int createOrGetConversation(int weddingId, int vendorId, int eventId,
                                       VendorCategory serviceCategory, int guestCount,
                                       BigDecimal sharedEventBudget) throws SQLException {
        String selectSql = "SELECT conversation_id FROM conversations WHERE wedding_id = ? AND vendor_id = ? AND event_id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setInt(1, weddingId);
                ps.setInt(2, vendorId);
                ps.setInt(3, eventId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt("conversation_id");
                    }
                }
            }

            String insertSql = "INSERT INTO conversations (wedding_id, vendor_id, event_id, service_category, shared_guest_count, shared_event_budget) "
                             + "VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, weddingId);
                ps.setInt(2, vendorId);
                ps.setInt(3, eventId);
                ps.setString(4, serviceCategory.name());
                ps.setInt(5, guestCount);
                if (sharedEventBudget != null) {
                    ps.setBigDecimal(6, sharedEventBudget);
                } else {
                    ps.setNull(6, Types.DECIMAL);
                }
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
        }
        throw new SQLException("Creating conversation failed, no ID obtained.");
    }

    public Conversation findConversationById(int conversationId) throws SQLException {
        String sql = "SELECT c.*, v.business_name AS vendor_name, w.family_name, w.wedding_date, w.place AS wedding_place, "
                   + "e.event_name, e.event_date "
                   + "FROM conversations c "
                   + "JOIN vendors v ON c.vendor_id = v.vendor_id "
                   + "JOIN weddings w ON c.wedding_id = w.wedding_id "
                   + "JOIN events e ON c.event_id = e.event_id "
                   + "WHERE c.conversation_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapConversationRow(rs, 0);
                }
            }
        }
        return null;
    }

    public List<Conversation> findConversationsByWeddingId(int weddingId, int currentUserId) throws SQLException {
        String sql = "SELECT c.*, v.business_name AS vendor_name, w.family_name, w.wedding_date, w.place AS wedding_place, "
                   + "e.event_name, e.event_date, "
                   + "(SELECT COUNT(*) FROM messages m WHERE m.conversation_id = c.conversation_id AND m.sender_user_id <> ? AND m.is_read = FALSE) AS unread_count "
                   + "FROM conversations c "
                   + "JOIN vendors v ON c.vendor_id = v.vendor_id "
                   + "JOIN weddings w ON c.wedding_id = w.wedding_id "
                   + "JOIN events e ON c.event_id = e.event_id "
                   + "WHERE c.wedding_id = ? ORDER BY c.created_at DESC";
        List<Conversation> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, currentUserId);
            ps.setInt(2, weddingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapConversationRow(rs, rs.getInt("unread_count")));
                }
            }
        }
        return list;
    }

    public List<Conversation> findConversationsByVendorId(int vendorId, int currentUserId) throws SQLException {
        String sql = "SELECT c.*, v.business_name AS vendor_name, w.family_name, w.wedding_date, w.place AS wedding_place, "
                   + "e.event_name, e.event_date, "
                   + "(SELECT COUNT(*) FROM messages m WHERE m.conversation_id = c.conversation_id AND m.sender_user_id <> ? AND m.is_read = FALSE) AS unread_count "
                   + "FROM conversations c "
                   + "JOIN vendors v ON c.vendor_id = v.vendor_id "
                   + "JOIN weddings w ON c.wedding_id = w.wedding_id "
                   + "JOIN events e ON c.event_id = e.event_id "
                   + "WHERE c.vendor_id = ? ORDER BY c.created_at DESC";
        List<Conversation> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, currentUserId);
            ps.setInt(2, vendorId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapConversationRow(rs, rs.getInt("unread_count")));
                }
            }
        }
        return list;
    }

    public void sendMessage(int conversationId, int senderUserId, String content) throws SQLException {
        String sql = "INSERT INTO messages (conversation_id, sender_user_id, content) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, senderUserId);
            ps.setString(3, content);
            ps.executeUpdate();
        }
    }

    public List<Message> findMessagesByConversationId(int conversationId) throws SQLException {
        String sql = "SELECT m.*, u.username AS sender_username FROM messages m "
                   + "JOIN users u ON m.sender_user_id = u.user_id "
                   + "WHERE m.conversation_id = ? ORDER BY m.sent_at ASC, m.message_id ASC";
        List<Message> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Message m = new Message();
                    m.setMessageId(rs.getInt("message_id"));
                    m.setConversationId(rs.getInt("conversation_id"));
                    m.setSenderUserId(rs.getInt("sender_user_id"));
                    m.setContent(rs.getString("content"));
                    m.setRead(rs.getBoolean("is_read"));
                    m.setSentAt(rs.getTimestamp("sent_at"));
                    m.setSenderUsername(rs.getString("sender_username"));
                    list.add(m);
                }
            }
        }
        return list;
    }

    public void markConversationAsRead(int conversationId, int readerUserId) throws SQLException {
        String sql = "UPDATE messages SET is_read = TRUE WHERE conversation_id = ? AND sender_user_id <> ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, readerUserId);
            ps.executeUpdate();
        }
    }

    public int countUnreadForWedding(int weddingId, int familyUserId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM messages m "
                   + "JOIN conversations c ON m.conversation_id = c.conversation_id "
                   + "WHERE c.wedding_id = ? AND m.sender_user_id <> ? AND m.is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, weddingId);
            ps.setInt(2, familyUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    public int countUnreadForVendor(int vendorId, int vendorUserId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM messages m "
                   + "JOIN conversations c ON m.conversation_id = c.conversation_id "
                   + "WHERE c.vendor_id = ? AND m.sender_user_id <> ? AND m.is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, vendorId);
            ps.setInt(2, vendorUserId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return 0;
    }

    private Conversation mapConversationRow(ResultSet rs, int unreadCount) throws SQLException {
        Conversation c = new Conversation();
        c.setConversationId(rs.getInt("conversation_id"));
        c.setWeddingId(rs.getInt("wedding_id"));
        c.setVendorId(rs.getInt("vendor_id"));
        c.setEventId(rs.getInt("event_id"));
        c.setServiceCategory(VendorCategory.valueOf(rs.getString("service_category")));
        c.setSharedGuestCount(rs.getInt("shared_guest_count"));
        c.setSharedEventBudget(rs.getBigDecimal("shared_event_budget"));
        c.setCreatedAt(rs.getTimestamp("created_at"));
        c.setVendorName(rs.getString("vendor_name"));
        c.setFamilyName(rs.getString("family_name"));
        c.setEventName(rs.getString("event_name"));
        c.setEventDate(rs.getDate("event_date"));
        c.setWeddingDate(rs.getDate("wedding_date"));
        c.setWeddingPlace(rs.getString("wedding_place"));
        c.setUnreadCount(unreadCount);
        return c;
    }
}
