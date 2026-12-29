package com.wedding.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

public class Quotation {
    private int quotationId;
    private int conversationId;
    private int vendorId;
    private PricingType pricingType;
    private BigDecimal rateOrAmount;
    private BigDecimal totalAmount;
    private String inclusions;
    private Date validUntil;
    private QuotationStatus status;
    private Timestamp createdAt;

    // Display fields
    private String vendorName;
    private VendorCategory vendorCategory;
    private VendorCategory requestedCategory;
    private int eventId;
    private String eventName;
    private int weddingId;
    private String familyName;

    public Quotation() {}

    public int getQuotationId() { return quotationId; }
    public void setQuotationId(int quotationId) { this.quotationId = quotationId; }

    public int getConversationId() { return conversationId; }
    public void setConversationId(int conversationId) { this.conversationId = conversationId; }

    public int getVendorId() { return vendorId; }
    public void setVendorId(int vendorId) { this.vendorId = vendorId; }

    public PricingType getPricingType() { return pricingType; }
    public void setPricingType(PricingType pricingType) { this.pricingType = pricingType; }

    public BigDecimal getRateOrAmount() { return rateOrAmount; }
    public void setRateOrAmount(BigDecimal rateOrAmount) { this.rateOrAmount = rateOrAmount; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public String getInclusions() { return inclusions; }
    public void setInclusions(String inclusions) { this.inclusions = inclusions; }

    public Date getValidUntil() { return validUntil; }
    public void setValidUntil(Date validUntil) { this.validUntil = validUntil; }

    public QuotationStatus getStatus() { return status; }
    public void setStatus(QuotationStatus status) { this.status = status; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public String getVendorName() { return vendorName; }
    public void setVendorName(String vendorName) { this.vendorName = vendorName; }

    public VendorCategory getVendorCategory() { return vendorCategory; }
    public void setVendorCategory(VendorCategory vendorCategory) { this.vendorCategory = vendorCategory; }

    public VendorCategory getRequestedCategory() { return requestedCategory; }
    public void setRequestedCategory(VendorCategory requestedCategory) { this.requestedCategory = requestedCategory; }

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }

    public int getWeddingId() { return weddingId; }
    public void setWeddingId(int weddingId) { this.weddingId = weddingId; }

    public String getFamilyName() { return familyName; }
    public void setFamilyName(String familyName) { this.familyName = familyName; }
}
