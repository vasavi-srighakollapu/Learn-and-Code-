package com.wedding.model;

import java.math.BigDecimal;
import java.sql.Date;

public class WeddingFamily {
    private int weddingId;
    private int userId;
    private String familyName;
    private Date weddingDate;
    private String place;
    private String location;
    private int guestCount;
    private BigDecimal totalBudget;

    public WeddingFamily() {}

    public int getWeddingId() { return weddingId; }
    public void setWeddingId(int weddingId) { this.weddingId = weddingId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getFamilyName() { return familyName; }
    public void setFamilyName(String familyName) { this.familyName = familyName; }

    public Date getWeddingDate() { return weddingDate; }
    public void setWeddingDate(Date weddingDate) { this.weddingDate = weddingDate; }

    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public int getGuestCount() { return guestCount; }
    public void setGuestCount(int guestCount) { this.guestCount = guestCount; }

    public BigDecimal getTotalBudget() { return totalBudget; }
    public void setTotalBudget(BigDecimal totalBudget) { this.totalBudget = totalBudget; }
}
