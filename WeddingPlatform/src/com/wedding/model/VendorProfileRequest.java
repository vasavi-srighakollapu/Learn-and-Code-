package com.wedding.model;

import java.math.BigDecimal;

public record VendorProfileRequest(
        int userId,
        String businessName,
        VendorCategory category,
        String servicesOffered,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        String cityArea,
        String phone,
        String email
) {}
