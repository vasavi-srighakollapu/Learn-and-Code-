package com.wedding.model;

import java.util.Objects;

public record EnquiryRequest(
        WeddingFamily wedding,
        Event event,
        Vendor vendor,
        VendorCategory requestedCategory,
        boolean shareEventBudget,
        int senderUserId,
        String enquiryText
) {
    public EnquiryRequest {
        Objects.requireNonNull(wedding, "Wedding cannot be null.");
        Objects.requireNonNull(event, "Event cannot be null.");
        Objects.requireNonNull(vendor, "Vendor cannot be null.");
        Objects.requireNonNull(requestedCategory, "Requested category cannot be null.");
        if (senderUserId <= 0) {
            throw new IllegalArgumentException("Sender user ID must be positive.");
        }
        if (enquiryText == null || enquiryText.isBlank()) {
            throw new IllegalArgumentException("Enquiry message cannot be empty.");
        }
        enquiryText = enquiryText.trim();
    }
}
