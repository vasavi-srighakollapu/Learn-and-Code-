package com.wedding.service;

import com.wedding.dao.EventDAO;
import com.wedding.dao.WeddingDAO;
import com.wedding.model.Event;
import com.wedding.model.EventService;
import com.wedding.model.WeddingFamily;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;

public class WeddingService {
    private static final String[] DEFAULT_EVENTS = {"Haldi", "Sangeet", "Wedding", "Reception"};

    private final WeddingDAO weddingDAO = new WeddingDAO();
    private final EventDAO eventDAO = new EventDAO();

    public WeddingFamily getWeddingByUserId(int userId) throws SQLException {
        return weddingDAO.findByUserId(userId);
    }

    public WeddingFamily setupWedding(int userId, String familyName, Date weddingDate,
                                      String place, String location, int guestCount,
                                      BigDecimal totalBudget) throws SQLException {
        validateWeddingInputs(familyName, guestCount, totalBudget);
        WeddingFamily existing = weddingDAO.findByUserId(userId);
        if (existing == null) {
            WeddingFamily w = new WeddingFamily();
            w.setUserId(userId);
            w.setFamilyName(familyName.trim());
            w.setWeddingDate(weddingDate);
            w.setPlace(place.trim());
            w.setLocation(location.trim());
            w.setGuestCount(guestCount);
            w.setTotalBudget(totalBudget);
            weddingDAO.createWedding(w);

            for (String eventName : DEFAULT_EVENTS) {
                Event e = new Event();
                e.setWeddingId(w.getWeddingId());
                e.setEventName(eventName);
                e.setEventDate(weddingDate);
                e.setAllocatedBudget(BigDecimal.ZERO);
                e.setCommittedAmount(BigDecimal.ZERO);
                eventDAO.createEvent(e);
            }
            return w;
        } else {
            BigDecimal allocatedSum = getTotalAllocatedBudget(existing.getWeddingId());
            if (totalBudget.compareTo(allocatedSum) < 0) {
                throw new IllegalArgumentException(
                        "Total budget cannot be less than already allocated event budgets (" + allocatedSum + ").");
            }
            existing.setFamilyName(familyName.trim());
            existing.setWeddingDate(weddingDate);
            existing.setPlace(place.trim());
            existing.setLocation(location.trim());
            existing.setGuestCount(guestCount);
            existing.setTotalBudget(totalBudget);
            weddingDAO.updateWedding(existing);
            return existing;
        }
    }

    public Event addEvent(int weddingId, String eventName, Date eventDate) throws SQLException {
        if (eventName == null || eventName.isBlank()) {
            throw new IllegalArgumentException("Event name cannot be empty.");
        }
        Event e = new Event();
        e.setWeddingId(weddingId);
        e.setEventName(eventName.trim());
        e.setEventDate(eventDate);
        e.setAllocatedBudget(BigDecimal.ZERO);
        e.setCommittedAmount(BigDecimal.ZERO);
        eventDAO.createEvent(e);
        return e;
    }

    public List<Event> getEvents(int weddingId) throws SQLException {
        return eventDAO.findByWeddingId(weddingId);
    }

    public List<EventService> getEventServices(int eventId) throws SQLException {
        return eventDAO.findServicesByEventId(eventId);
    }

    public BigDecimal getTotalAllocatedBudget(int weddingId) throws SQLException {
        BigDecimal sum = BigDecimal.ZERO;
        for (Event e : eventDAO.findByWeddingId(weddingId)) {
            sum = sum.add(e.getAllocatedBudget());
        }
        return sum;
    }

    public BigDecimal getRemainingToAllocate(WeddingFamily wedding) throws SQLException {
        return wedding.getTotalBudget().subtract(getTotalAllocatedBudget(wedding.getWeddingId()));
    }

    public void setEventBudget(WeddingFamily wedding, int eventId, BigDecimal newBudget) throws SQLException {
        if (newBudget == null || newBudget.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Budget amount must be greater than zero.");
        }
        Event target = eventDAO.findById(eventId);
        if (target == null || target.getWeddingId() != wedding.getWeddingId()) {
            throw new IllegalArgumentException("Event not found for this wedding.");
        }
        if (newBudget.compareTo(target.getCommittedAmount()) < 0) {
            throw new IllegalArgumentException("Event budget cannot be less than committed amount (" + target.getCommittedAmount() + ").");
        }
        BigDecimal otherEventsTotal = getTotalAllocatedBudget(wedding.getWeddingId()).subtract(target.getAllocatedBudget());
        if (otherEventsTotal.add(newBudget).compareTo(wedding.getTotalBudget()) > 0) {
            throw new IllegalArgumentException("Total of all event budgets cannot exceed total wedding budget (" + wedding.getTotalBudget() + ").");
        }
        eventDAO.updateAllocatedBudget(eventId, newBudget);
    }

    public void moveBudget(int weddingId, int fromEventId, int toEventId, BigDecimal amount) throws SQLException {
        if (fromEventId == toEventId) {
            throw new IllegalArgumentException("Source and destination events must be different.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount to move must be greater than zero.");
        }
        Event from = eventDAO.findById(fromEventId);
        Event to = eventDAO.findById(toEventId);
        if (from == null || to == null || from.getWeddingId() != weddingId || to.getWeddingId() != weddingId) {
            throw new IllegalArgumentException("Invalid event selection.");
        }
        BigDecimal uncommitted = from.getRemainingBudget();
        if (uncommitted.compareTo(amount) < 0) {
            throw new IllegalArgumentException(
                    "Insufficient uncommitted budget in " + from.getEventName() + " (available: " + uncommitted + ").");
        }
        eventDAO.moveBudget(fromEventId, toEventId, amount);
    }

    private void validateWeddingInputs(String familyName, int guestCount, BigDecimal totalBudget) {
        if (familyName == null || familyName.isBlank()) {
            throw new IllegalArgumentException("Family name cannot be empty.");
        }
        if (guestCount <= 0) {
            throw new IllegalArgumentException("Guest count must be greater than zero.");
        }
        if (totalBudget == null || totalBudget.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Total budget must be greater than zero.");
        }
    }
}
