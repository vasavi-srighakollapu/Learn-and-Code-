package com.wedding.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.Map;

public record WeddingSetupRequest(
        int userId,
        String familyName,
        Date weddingDate,
        String place,
        String location,
        int guestCount,
        BigDecimal totalBudget,
        Map<String, Date> eventDates,
        Map<String, Integer> eventGuestCounts
) {
    public WeddingSetupRequest {
        eventDates = eventDates == null ? Map.of() : Map.copyOf(eventDates);
        eventGuestCounts = eventGuestCounts == null ? Map.of() : Map.copyOf(eventGuestCounts);
    }
}
