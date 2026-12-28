package com.wedding.dao;

import com.wedding.exception.DataAccessException;
import com.wedding.model.Event;
import com.wedding.model.EventService;
import com.wedding.model.ServiceStatus;
import com.wedding.model.VendorCategory;
import com.wedding.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EventDAO {
    private static volatile boolean guestCountColumnVerified = false;

    public int createEvent(Event event) {
        String sql = "INSERT INTO events (wedding_id, event_name, event_date, guest_count, allocated_budget, committed_amount) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection()) {
            ensureGuestCountColumn(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, event.getWeddingId());
                ps.setString(2, event.getEventName());
                ps.setDate(3, event.getEventDate());
                ps.setInt(4, event.getGuestCount());
                ps.setBigDecimal(5, event.getAllocatedBudget());
                ps.setBigDecimal(6, event.getCommittedAmount());
                ps.executeUpdate();
                int id = extractGeneratedId(ps);
                event.setEventId(id);
                initializeEventServices(conn, id);
                return id;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create event: " + e.getMessage(), e);
        }
    }

    public List<Event> findByWeddingId(int weddingId) {
        String sql = "SELECT event_id, wedding_id, event_name, event_date, guest_count, allocated_budget, committed_amount "
                   + "FROM events WHERE wedding_id = ? ORDER BY event_date ASC, event_id ASC";
        List<Event> events = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection()) {
            ensureGuestCountColumn(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, weddingId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        events.add(mapEventRow(rs));
                    }
                }
                return events;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load events for wedding: " + e.getMessage(), e);
        }
    }

    public Optional<Event> findById(int eventId) {
        String sql = "SELECT event_id, wedding_id, event_name, event_date, guest_count, allocated_budget, committed_amount "
                   + "FROM events WHERE event_id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            ensureGuestCountColumn(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, eventId);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? Optional.of(mapEventRow(rs)) : Optional.empty();
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find event: " + e.getMessage(), e);
        }
    }

    public void updateAllocatedBudget(int eventId, BigDecimal allocatedBudget) {
        String sql = "UPDATE events SET allocated_budget = ? WHERE event_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, allocatedBudget);
            ps.setInt(2, eventId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update event budget.", e);
        }
    }

    public void updateEventDetails(int eventId, java.sql.Date eventDate, int guestCount) {
        String sql = "UPDATE events SET event_date = ?, guest_count = ? WHERE event_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, eventDate);
            ps.setInt(2, guestCount);
            ps.setInt(3, eventId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update event details.", e);
        }
    }

    public void moveBudget(int fromEventId, int toEventId, BigDecimal amount) {
        DBConnection.executeInTransaction(conn -> {
            adjustEventBudget(conn, "UPDATE events SET allocated_budget = allocated_budget - ? WHERE event_id = ?", fromEventId, amount);
            adjustEventBudget(conn, "UPDATE events SET allocated_budget = allocated_budget + ? WHERE event_id = ?", toEventId, amount);
        });
    }

    public void addCommittedAmount(Connection conn, int eventId, BigDecimal amount) {
        try {
            adjustEventBudget(conn, "UPDATE events SET committed_amount = committed_amount + ? WHERE event_id = ?", eventId, amount);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update committed amount.", e);
        }
    }

    public void updateServiceStatus(int eventId, VendorCategory category, ServiceStatus status) {
        try (Connection conn = DBConnection.getConnection()) {
            updateServiceStatus(conn, eventId, category, status);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update service status.", e);
        }
    }

    public void updateServiceStatus(Connection conn, int eventId, VendorCategory category, ServiceStatus status) {
        String sql = "INSERT INTO event_services (event_id, category, status) VALUES (?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE status = VALUES(status)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ps.setString(2, category.name());
            ps.setString(3, status.name());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update service status.", e);
        }
    }

    public List<EventService> findServicesByEventId(int eventId) {
        String sql = "SELECT event_service_id, event_id, category, status FROM event_services WHERE event_id = ? ORDER BY category";
        List<EventService> services = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    EventService service = new EventService();
                    service.setEventServiceId(rs.getInt("event_service_id"));
                    service.setEventId(rs.getInt("event_id"));
                    service.setCategory(VendorCategory.valueOf(rs.getString("category")));
                    service.setStatus(ServiceStatus.valueOf(rs.getString("status")));
                    services.add(service);
                }
            }
            return services;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to load event services.", e);
        }
    }

    private void initializeEventServices(Connection conn, int eventId) throws SQLException {
        String sql = "INSERT IGNORE INTO event_services (event_id, category, status) VALUES (?, ?, 'NOT_CONTACTED')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (VendorCategory category : VendorCategory.values()) {
                ps.setInt(1, eventId);
                ps.setString(2, category.name());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private void adjustEventBudget(Connection conn, String sql, int eventId, BigDecimal amount) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, amount);
            ps.setInt(2, eventId);
            ps.executeUpdate();
        }
    }

    private int extractGeneratedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        }
        throw new DataAccessException("Creating event failed, no ID obtained.");
    }

    private void ensureGuestCountColumn(Connection conn) throws SQLException {
        if (guestCountColumnVerified) {
            return;
        }
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getColumns(conn.getCatalog(), null, "events", "guest_count")) {
            if (!rs.next()) {
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate(
                            "ALTER TABLE events ADD COLUMN guest_count INT NOT NULL DEFAULT 1 CHECK (guest_count > 0) AFTER event_date");
                }
            }
        }
        guestCountColumnVerified = true;
    }

    private Event mapEventRow(ResultSet rs) throws SQLException {
        Event event = new Event();
        event.setEventId(rs.getInt("event_id"));
        event.setWeddingId(rs.getInt("wedding_id"));
        event.setEventName(rs.getString("event_name"));
        event.setEventDate(rs.getDate("event_date"));
        event.setGuestCount(rs.getInt("guest_count"));
        event.setAllocatedBudget(rs.getBigDecimal("allocated_budget"));
        event.setCommittedAmount(rs.getBigDecimal("committed_amount"));
        return event;
    }
}
