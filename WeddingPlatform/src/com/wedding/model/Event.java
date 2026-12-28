package com.wedding.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Date;

public class Event {
    private int eventId;
    private int weddingId;
    private String eventName;
    private Date eventDate;
    private int guestCount;
    private BigDecimal allocatedBudget = BigDecimal.ZERO;
    private BigDecimal committedAmount = BigDecimal.ZERO;

    public Event() {}

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public int getWeddingId() { return weddingId; }
    public void setWeddingId(int weddingId) { this.weddingId = weddingId; }

    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }

    public Date getEventDate() { return eventDate; }
    public void setEventDate(Date eventDate) { this.eventDate = eventDate; }

    public int getGuestCount() { return guestCount; }
    public void setGuestCount(int guestCount) { this.guestCount = guestCount; }

    public BigDecimal getAllocatedBudget() { return allocatedBudget; }
    public void setAllocatedBudget(BigDecimal allocatedBudget) { this.allocatedBudget = allocatedBudget; }

    public BigDecimal getCommittedAmount() { return committedAmount; }
    public void setCommittedAmount(BigDecimal committedAmount) { this.committedAmount = committedAmount; }

    public BigDecimal getRemainingBudget() {
        return allocatedBudget.subtract(committedAmount);
    }

    public double getUtilizationPercentage() {
        if (allocatedBudget == null || allocatedBudget.compareTo(BigDecimal.ZERO) == 0) {
            return 0.0;
        }
        return committedAmount
                .multiply(BigDecimal.valueOf(100))
                .divide(allocatedBudget, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
