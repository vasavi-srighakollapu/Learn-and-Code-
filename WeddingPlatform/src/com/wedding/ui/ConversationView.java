package com.wedding.ui;

import com.wedding.model.Conversation;
import com.wedding.model.Message;
import com.wedding.model.User;
import com.wedding.service.EnquiryMessageService;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public class ConversationView {
    private final ConsoleIO io;
    private final EnquiryMessageService messageService;

    public ConversationView(ConsoleIO io, EnquiryMessageService messageService) {
        this.io = io;
        this.messageService = messageService;
    }

    public void openFamilyInbox(User user, List<Conversation> conversations) {
        selectConversation(conversations, Conversation::getVendorName)
                .ifPresent(conv -> readAndReply(user, conv));
    }

    public void openVendorInbox(User user, List<Conversation> conversations) {
        selectConversation(conversations, Conversation::getFamilyName)
                .ifPresent(conv -> {
                    printVendorEnquiryHeader(conv);
                    readAndReply(user, conv);
                });
    }

    private Optional<Conversation> selectConversation(
            List<Conversation> conversations,
            Function<Conversation, String> counterpartName) {
        if (conversations.isEmpty()) {
            System.out.println("No conversations yet.");
            return Optional.empty();
        }
        for (int i = 0; i < conversations.size(); i++) {
            Conversation conv = conversations.get(i);
            System.out.printf("%d. %s | Event: %s (%s) | Service: %s | Unread: %d%n",
                    i + 1, counterpartName.apply(conv), conv.getEventName(),
                    conv.getEventDate(), conv.getServiceCategory(), conv.getUnreadCount());
        }
        int index = io.readInt("Open conversation number (0 to back): ") - 1;
        if (index < 0 || index >= conversations.size()) {
            return Optional.empty();
        }
        return Optional.of(conversations.get(index));
    }

    private void printVendorEnquiryHeader(Conversation conv) {
        String sharedBudget = conv.getSharedEventBudget() == null
                ? "Not shared"
                : conv.getSharedEventBudget().toString();
        System.out.printf("%n--- Enquiry Details: %s | Wedding: %s (%s) | Event: %s (%s) | Guests: %d | Budget: %s ---%n",
                conv.getFamilyName(), conv.getWeddingDate(), conv.getWeddingPlace(),
                conv.getEventName(), conv.getEventDate(), conv.getSharedGuestCount(), sharedBudget);
    }

    private void readAndReply(User user, Conversation conversation) {
        List<Message> messages = messageService.openConversation(conversation.getConversationId(), user.getUserId());
        for (Message message : messages) {
            System.out.printf("[%s] %s: %s%n", message.getSentAt(), message.getSenderUsername(), message.getContent());
        }
        String reply = io.readLine("Reply (leave blank to go back): ");
        if (!reply.isBlank()) {
            messageService.reply(conversation.getConversationId(), user.getUserId(), reply);
            System.out.println("Reply sent.");
        }
    }
}
