package com.wedding.service;

import com.wedding.dao.EventDAO;
import com.wedding.dao.MessageDAO;
import com.wedding.model.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class EnquiryMessageService {
    private final MessageDAO messageDAO = new MessageDAO();
    private final EventDAO eventDAO = new EventDAO();

    public int sendEnquiry(WeddingFamily wedding, Event event, Vendor vendor,
                           VendorCategory requestedCategory, boolean shareEventBudget,
                           int senderUserId, String enquiryText) throws SQLException {
        if (enquiryText == null || enquiryText.isBlank()) {
            throw new IllegalArgumentException("Enquiry message cannot be empty.");
        }
        BigDecimal sharedBudget = shareEventBudget ? event.getAllocatedBudget() : null;
        int convId = messageDAO.createOrGetConversation(
                wedding.getWeddingId(),
                vendor.getVendorId(),
                event.getEventId(),
                requestedCategory,
                wedding.getGuestCount(),
                sharedBudget);
        messageDAO.sendMessage(convId, senderUserId, enquiryText.trim());
        eventDAO.updateServiceStatus(event.getEventId(), requestedCategory, ServiceStatus.ENQUIRY_SENT);
        return convId;
    }

    public void reply(int conversationId, int senderUserId, String text) throws SQLException {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty.");
        }
        messageDAO.sendMessage(conversationId, senderUserId, text.trim());
    }

    public List<Message> openConversation(int conversationId, int readerUserId) throws SQLException {
        messageDAO.markConversationAsRead(conversationId, readerUserId);
        return messageDAO.findMessagesByConversationId(conversationId);
    }

    public Conversation getConversation(int conversationId) throws SQLException {
        return messageDAO.findConversationById(conversationId);
    }

    public List<Conversation> getFamilyConversations(int weddingId, int familyUserId) throws SQLException {
        return messageDAO.findConversationsByWeddingId(weddingId, familyUserId);
    }

    public List<Conversation> getVendorConversations(int vendorId, int vendorUserId) throws SQLException {
        return messageDAO.findConversationsByVendorId(vendorId, vendorUserId);
    }

    public int getUnreadCountForFamily(int weddingId, int familyUserId) throws SQLException {
        return messageDAO.countUnreadForWedding(weddingId, familyUserId);
    }

    public int getUnreadCountForVendor(int vendorId, int vendorUserId) throws SQLException {
        return messageDAO.countUnreadForVendor(vendorId, vendorUserId);
    }
}
