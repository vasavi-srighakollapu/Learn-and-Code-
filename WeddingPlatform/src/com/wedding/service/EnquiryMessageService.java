package com.wedding.service;

import com.wedding.dao.EventDAO;
import com.wedding.dao.MessageDAO;
import com.wedding.model.Conversation;
import com.wedding.model.EnquiryRequest;
import com.wedding.model.Message;
import com.wedding.model.ServiceStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class EnquiryMessageService {
    private final MessageDAO messageDAO = new MessageDAO();
    private final EventDAO eventDAO = new EventDAO();

    public int sendEnquiry(EnquiryRequest request) {
        BigDecimal sharedBudget = request.shareEventBudget() ? request.event().getAllocatedBudget() : null;
        int conversationId = messageDAO.createOrGetConversation(
                request.wedding().getWeddingId(),
                request.vendor().getVendorId(),
                request.event().getEventId(),
                request.requestedCategory(),
                request.wedding().getGuestCount(),
                sharedBudget);
        messageDAO.sendMessage(conversationId, request.senderUserId(), request.enquiryText());
        eventDAO.updateServiceStatus(request.event().getEventId(), request.requestedCategory(), ServiceStatus.ENQUIRY_SENT);
        return conversationId;
    }

    public void reply(int conversationId, int senderUserId, String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty.");
        }
        messageDAO.sendMessage(conversationId, senderUserId, text.trim());
    }

    public List<Message> openConversation(int conversationId, int readerUserId) {
        messageDAO.markConversationAsRead(conversationId, readerUserId);
        return messageDAO.findMessagesByConversationId(conversationId);
    }

    public Optional<Conversation> getConversation(int conversationId) {
        return messageDAO.findConversationById(conversationId);
    }

    public List<Conversation> getFamilyConversations(int weddingId, int familyUserId) {
        return messageDAO.findConversationsByWeddingId(weddingId, familyUserId);
    }

    public List<Conversation> getVendorConversations(int vendorId, int vendorUserId) {
        return messageDAO.findConversationsByVendorId(vendorId, vendorUserId);
    }

    public int getUnreadCountForFamily(int weddingId, int familyUserId) {
        return messageDAO.countUnreadForWedding(weddingId, familyUserId);
    }

    public int getUnreadCountForVendor(int vendorId, int vendorUserId) {
        return messageDAO.countUnreadForVendor(vendorId, vendorUserId);
    }
}
