package com.wedding.dao;

import com.wedding.exception.DataAccessException;
import com.wedding.model.Conversation;
import com.wedding.model.Message;
import com.wedding.model.VendorCategory;
import com.wedding.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MessageDAO {

    public int createOrGetConversation(int weddingId, int vendorId, int eventId,
                                       VendorCategory serviceCategory, int guestCount,
                                       BigDecimal sharedEventBudget) {
        try (Connection conn = DBConnection.getConnection()) {
            Optional<Integer> existingId = findExistingConversationId(conn, weddingId, vendorId, eventId);
            if (existingId.isPresent()) {
                return existingId.get();
            }
            return insertConversation(conn, weddingId, vendorId, eventId, serviceCategory, guestCount, sharedEventBudget);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to open or create conversation.", e);
        }
    }

    public Optional<Conversation> findConversationById(int conversationId) {
        String sql = "SELECT c.*, v.business_name AS vendor_name, w.family_name, w.wedding_date, "
                   + "w.place AS wedding_place, e.event_name, e.event_date "
                   + "FROM conversations c "
                   + "JOIN vendors v ON c.vendor_id = v.vendor_id "
                   + "JOIN weddings w ON c.wedding_id = w.wedding_id "
                   + "JOIN events e ON c.event_id = e.event_id "
                   + "WHERE c.conversation_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapConversationRow(rs, 0)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load conversation.", e);
        }
    }

    public List<Conversation> findConversationsByWeddingId(int weddingId, int currentUserId) {
        return findConversationsByOwner("c.wedding_id", weddingId, currentUserId);
    }

    public List<Conversation> findConversationsByVendorId(int vendorId, int currentUserId) {
        return findConversationsByOwner("c.vendor_id", vendorId, currentUserId);
    }

    public void sendMessage(int conversationId, int senderUserId, String content) {
        String sql = "INSERT INTO messages (conversation_id, sender_user_id, content) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, senderUserId);
            ps.setString(3, content);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to send message.", e);
        }
    }

    public List<Message> findMessagesByConversationId(int conversationId) {
        String sql = "SELECT m.*, u.username AS sender_username FROM messages m "
                   + "JOIN users u ON m.sender_user_id = u.user_id "
                   + "WHERE m.conversation_id = ? ORDER BY m.sent_at ASC, m.message_id ASC";
        List<Message> messages = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    messages.add(mapMessageRow(rs));
                }
            }
            return messages;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load messages.", e);
        }
    }

    public void markConversationAsRead(int conversationId, int readerUserId) {
        String sql = "UPDATE messages SET is_read = TRUE WHERE conversation_id = ? AND sender_user_id <> ? AND is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, conversationId);
            ps.setInt(2, readerUserId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to mark messages as read.", e);
        }
    }

    public int countUnreadForWedding(int weddingId, int familyUserId) {
        return countUnread("c.wedding_id", weddingId, familyUserId);
    }

    public int countUnreadForVendor(int vendorId, int vendorUserId) {
        return countUnread("c.vendor_id", vendorId, vendorUserId);
    }

    private Optional<Integer> findExistingConversationId(Connection conn, int weddingId, int vendorId, int eventId)
            throws SQLException {
        String sql = "SELECT conversation_id FROM conversations WHERE wedding_id = ? AND vendor_id = ? AND event_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, weddingId);
            ps.setInt(2, vendorId);
            ps.setInt(3, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(rs.getInt("conversation_id")) : Optional.empty();
            }
        }
    }

    private int insertConversation(Connection conn, int weddingId, int vendorId, int eventId,
                                   VendorCategory serviceCategory, int guestCount,
                                   BigDecimal sharedEventBudget) throws SQLException {
        String sql = "INSERT INTO conversations (wedding_id, vendor_id, event_id, service_category, shared_guest_count, shared_event_budget) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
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
        throw new DataAccessException("Creating conversation failed, no ID obtained.");
    }

    private List<Conversation> findConversationsByOwner(String ownerColumn, int ownerId, int currentUserId) {
        String sql = "SELECT c.*, v.business_name AS vendor_name, w.family_name, w.wedding_date, w.place AS wedding_place, "
                   + "e.event_name, e.event_date, "
                   + "(SELECT COUNT(*) FROM messages m WHERE m.conversation_id = c.conversation_id "
                   + " AND m.sender_user_id <> ? AND m.is_read = FALSE) AS unread_count "
                   + "FROM conversations c "
                   + "JOIN vendors v ON c.vendor_id = v.vendor_id "
                   + "JOIN weddings w ON c.wedding_id = w.wedding_id "
                   + "JOIN events e ON c.event_id = e.event_id "
                   + "WHERE " + ownerColumn + " = ? ORDER BY c.created_at DESC";
        List<Conversation> conversations = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, currentUserId);
            ps.setInt(2, ownerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    conversations.add(mapConversationRow(rs, rs.getInt("unread_count")));
                }
            }
            return conversations;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load conversations.", e);
        }
    }

    private int countUnread(String ownerColumn, int ownerId, int userId) {
        String sql = "SELECT COUNT(*) FROM messages m "
                   + "JOIN conversations c ON m.conversation_id = c.conversation_id "
                   + "WHERE " + ownerColumn + " = ? AND m.sender_user_id <> ? AND m.is_read = FALSE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ownerId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to count unread messages.", e);
        }
    }

    private Message mapMessageRow(ResultSet rs) throws SQLException {
        Message message = new Message();
        message.setMessageId(rs.getInt("message_id"));
        message.setConversationId(rs.getInt("conversation_id"));
        message.setSenderUserId(rs.getInt("sender_user_id"));
        message.setContent(rs.getString("content"));
        message.setRead(rs.getBoolean("is_read"));
        message.setSentAt(rs.getTimestamp("sent_at"));
        message.setSenderUsername(rs.getString("sender_username"));
        return message;
    }

    private Conversation mapConversationRow(ResultSet rs, int unreadCount) throws SQLException {
        Conversation conversation = new Conversation();
        conversation.setConversationId(rs.getInt("conversation_id"));
        conversation.setWeddingId(rs.getInt("wedding_id"));
        conversation.setVendorId(rs.getInt("vendor_id"));
        conversation.setEventId(rs.getInt("event_id"));
        conversation.setServiceCategory(VendorCategory.valueOf(rs.getString("service_category")));
        conversation.setSharedGuestCount(rs.getInt("shared_guest_count"));
        conversation.setSharedEventBudget(rs.getBigDecimal("shared_event_budget"));
        conversation.setCreatedAt(rs.getTimestamp("created_at"));
        conversation.setVendorName(rs.getString("vendor_name"));
        conversation.setFamilyName(rs.getString("family_name"));
        conversation.setEventName(rs.getString("event_name"));
        conversation.setEventDate(rs.getDate("event_date"));
        conversation.setWeddingDate(rs.getDate("wedding_date"));
        conversation.setWeddingPlace(rs.getString("wedding_place"));
        conversation.setUnreadCount(unreadCount);
        return conversation;
    }
}
