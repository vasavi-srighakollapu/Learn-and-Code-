package com.wedding.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

public class Conversation {
    private int conversationId;
    private int weddingId;
    private int vendorId;
    private int eventId;
    private VendorCategory serviceCategory;
    private int sharedGuestCount;
    private BigDecimal sharedEventBudget;
    private Timestamp createdAt;

    // Display fields for inbox views
    private String vendorName;
    private String familyName;
    private String eventName;
    private Date eventDate;
    private Date weddingDate;
    private String weddingPlace;
    private int unreadCount;

    public Conversation() {}

    public int getConversationId() { return conversationId; }
    public void setConversationId(int conversationId) { this.conversationId = conversationId; }

    public int getWeddingId() { return weddingId; }
    public void setWeddingId(int weddingId) { this.weddingId = weddingId; }

    public int getVendorId() { return vendorId; }
    public void setVendorId(int vendorId) { this.vendorId = vendorId; }

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public VendorCategory getServiceCategory() { return serviceCategory; }
    public void setServiceCategory(VendorCategory serviceCategory) { this.serviceCategory = serviceCategory; }

    public int getSharedGuestCount() { return sharedGuestCount; }
    public void setSharedGuestCount(int sharedGuestCount) { this.sharedGuestCount = sharedGuestCount; }

    public BigDecimal getSharedEventBudget() { return sharedEventBudget; }
    public void setSharedEventBudget(BigDecimal sharedEventBudget) { this.sharedEventBudget = sharedEventBudget; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public String getVendorName() { return vendorName; }
    public void setVendorName(String vendorName) { this.vendorName = vendorName; }

    public String getFamilyName() { return familyName; }
    public void setFamilyName(String familyName) { this.familyName = familyName; }

    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }

    public Date getEventDate() { return eventDate; }
    public void setEventDate(Date eventDate) { this.eventDate = eventDate; }

    public Date getWeddingDate() { return weddingDate; }
    public void setWeddingDate(Date weddingDate) { this.weddingDate = weddingDate; }

    public String getWeddingPlace() { return weddingPlace; }
    public void setWeddingPlace(String weddingPlace) { this.weddingPlace = weddingPlace; }

    public int getUnreadCount() { return unreadCount; }
    public void setUnreadCount(int unreadCount) { this.unreadCount = unreadCount; }
}
