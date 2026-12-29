package com.wedding.model;

import java.math.BigDecimal;
import java.sql.Date;

public record QuotationRequest(
        int vendorId,
        int conversationId,
        PricingType pricingType,
        BigDecimal rateOrAmount,
        String inclusions,
        Date validUntil
) {}
