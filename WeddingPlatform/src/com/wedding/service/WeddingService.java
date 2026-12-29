package com.wedding.service;

import com.wedding.dao.EventDAO;
import com.wedding.dao.WeddingDAO;
import com.wedding.model.Event;
import com.wedding.model.EventService;
import com.wedding.model.WeddingFamily;
import com.wedding.model.WeddingSetupRequest;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.List;
import java.util.Optional;

public class WeddingService {
    public static final List<String> DEFAULT_EVENTS = List.of("Haldi", "Sangeet", "Wedding", "Reception");

    private final WeddingDAO weddingDAO;
    private final EventDAO eventDAO;

    public WeddingService() {
        this(new WeddingDAO(), new EventDAO());
    }

    public WeddingService(WeddingDAO weddingDAO, EventDAO eventDAO) {
        this.weddingDAO = weddingDAO;
        this.eventDAO = eventDAO;
    }

    public Optional<WeddingFamily> getWeddingByUserId(int userId) {
        return weddingDAO.findByUserId(userId);
    }

    public WeddingFamily setupWedding(WeddingSetupRequest request) {
        validateWeddingInputs(request);
        Optional<WeddingFamily> existing = weddingDAO.findByUserId(request.userId());
        return existing.isPresent()
                ? updateExistingWedding(existing.get(), request)
                : createNewWeddingWithDefaultEvents(request);
    }

    public Event addEvent(int weddingId, String eventName, Date eventDate, int guestCount) {
        if (eventName == null || eventName.isBlank()) {
            throw new IllegalArgumentException("Event name cannot be empty.");
        }
        if (guestCount <= 0) {
            throw new IllegalArgumentException("Event guest count must be greater than zero.");
        }
        Event event = buildEmptyEvent(weddingId, eventName.trim(), eventDate, guestCount);
        eventDAO.createEvent(event);
        return event;
    }

    public List<Event> getEvents(int weddingId) {
        return eventDAO.findByWeddingId(weddingId);
    }

    public List<EventService> getEventServices(int eventId) {
        return eventDAO.findServicesByEventId(eventId);
    }

    public BigDecimal getTotalAllocatedBudget(int weddingId) {
        return eventDAO.findByWeddingId(weddingId).stream()
                .map(Event::getAllocatedBudget)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getRemainingToAllocate(WeddingFamily wedding) {
        return wedding.getTotalBudget().subtract(getTotalAllocatedBudget(wedding.getWeddingId()));
    }

    public void setEventBudget(WeddingFamily wedding, int eventId, BigDecimal newBudget) {
        if (newBudget == null || newBudget.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Budget amount must be greater than zero.");
        }
        Event target = findWeddingEvent(wedding.getWeddingId(), eventId);
        if (newBudget.compareTo(target.getCommittedAmount()) < 0) {
            throw new IllegalArgumentException(
                    "Event budget cannot be less than committed amount (" + target.getCommittedAmount() + ").");
        }
        BigDecimal otherEventsTotal = getTotalAllocatedBudget(wedding.getWeddingId())
                .subtract(target.getAllocatedBudget());
        if (otherEventsTotal.add(newBudget).compareTo(wedding.getTotalBudget()) > 0) {
            throw new IllegalArgumentException(
                    "Total of all event budgets cannot exceed total wedding budget (" + wedding.getTotalBudget() + ").");
        }
        eventDAO.updateAllocatedBudget(eventId, newBudget);
    }

    public void moveBudget(int weddingId, int fromEventId, int toEventId, BigDecimal amount) {
        if (fromEventId == toEventId) {
            throw new IllegalArgumentException("Source and destination events must be different.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount to move must be greater than zero.");
        }
        Event from = findWeddingEvent(weddingId, fromEventId);
        findWeddingEvent(weddingId, toEventId);
        BigDecimal uncommitted = from.getRemainingBudget();
        if (uncommitted.compareTo(amount) < 0) {
            throw new IllegalArgumentException(
                    "Insufficient uncommitted budget in " + from.getEventName() + " (available: " + uncommitted + ").");
        }
        eventDAO.moveBudget(fromEventId, toEventId, amount);
    }

    private WeddingFamily createNewWeddingWithDefaultEvents(WeddingSetupRequest request) {
        WeddingFamily wedding = new WeddingFamily();
        wedding.setUserId(request.userId());
        populateWeddingFields(wedding, request);
        weddingDAO.createWedding(wedding);
        for (String eventName : DEFAULT_EVENTS) {
            Date eventDate = request.eventDates().getOrDefault(eventName, request.weddingDate());
            int eventGuests = request.eventGuestCounts().getOrDefault(eventName, request.guestCount());
            eventDAO.createEvent(buildEmptyEvent(wedding.getWeddingId(), eventName, eventDate, eventGuests));
        }
        return wedding;
    }

    private WeddingFamily updateExistingWedding(WeddingFamily existing, WeddingSetupRequest request) {
        BigDecimal allocatedSum = getTotalAllocatedBudget(existing.getWeddingId());
        if (request.totalBudget().compareTo(allocatedSum) < 0) {
            throw new IllegalArgumentException(
                    "Total budget cannot be less than already allocated event budgets (" + allocatedSum + ").");
        }
        populateWeddingFields(existing, request);
        weddingDAO.updateWedding(existing);
        if (!request.eventDates().isEmpty() || !request.eventGuestCounts().isEmpty()) {
            for (Event event : eventDAO.findByWeddingId(existing.getWeddingId())) {
                Date updatedDate = request.eventDates().getOrDefault(event.getEventName(), event.getEventDate());
                int updatedGuests = request.eventGuestCounts().getOrDefault(event.getEventName(), event.getGuestCount());
                eventDAO.updateEventDetails(event.getEventId(), updatedDate, updatedGuests);
            }
        }
        return existing;
    }

    private void populateWeddingFields(WeddingFamily wedding, WeddingSetupRequest request) {
        wedding.setFamilyName(request.familyName().trim());
        wedding.setWeddingDate(request.weddingDate());
        wedding.setPlace(request.place().trim());
        wedding.setLocation(request.location().trim());
        wedding.setGuestCount(request.guestCount());
        wedding.setTotalBudget(request.totalBudget());
    }

    private Event buildEmptyEvent(int weddingId, String eventName, Date eventDate, int guestCount) {
        Event event = new Event();
        event.setWeddingId(weddingId);
        event.setEventName(eventName);
        event.setEventDate(eventDate);
        event.setGuestCount(guestCount);
        event.setAllocatedBudget(BigDecimal.ZERO);
        event.setCommittedAmount(BigDecimal.ZERO);
        return event;
    }

    private Event findWeddingEvent(int weddingId, int eventId) {
        return eventDAO.findById(eventId)
                .filter(event -> event.getWeddingId() == weddingId)
                .orElseThrow(() -> new IllegalArgumentException("Event not found for this wedding."));
    }

    private void validateWeddingInputs(WeddingSetupRequest request) {
        if (request.familyName() == null || request.familyName().isBlank()) {
            throw new IllegalArgumentException("Family name cannot be empty.");
        }
        if (request.guestCount() <= 0) {
            throw new IllegalArgumentException("Guest count must be greater than zero.");
        }
        for (Integer count : request.eventGuestCounts().values()) {
            if (count == null || count <= 0) {
                throw new IllegalArgumentException("Each event guest count must be greater than zero.");
            }
        }
        if (request.totalBudget() == null || request.totalBudget().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Total budget must be greater than zero.");
        }
    }
}
