package com.wedding.model;

public class EventService {
    private int eventServiceId;
    private int eventId;
    private VendorCategory category;
    private ServiceStatus status;

    public EventService() {}

    public int getEventServiceId() { return eventServiceId; }
    public void setEventServiceId(int eventServiceId) { this.eventServiceId = eventServiceId; }

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public VendorCategory getCategory() { return category; }
    public void setCategory(VendorCategory category) { this.category = category; }

    public ServiceStatus getStatus() { return status; }
    public void setStatus(ServiceStatus status) { this.status = status; }
}
