package com.wedding.dao;

import com.wedding.model.Event;
import com.wedding.model.EventService;
import com.wedding.model.ServiceStatus;
import com.wedding.model.VendorCategory;
import com.wedding.util.DBConnection;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EventDAO {

    public int createEvent(Event event) throws SQLException {
        String sql = "INSERT INTO events (wedding_id, event_name, event_date, allocated_budget, committed_amount) "
                   + "VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, event.getWeddingId());
            ps.setString(2, event.getEventName());
            ps.setDate(3, event.getEventDate());
            ps.setBigDecimal(4, event.getAllocatedBudget());
            ps.setBigDecimal(5, event.getCommittedAmount());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    event.setEventId(id);
                    initializeEventServices(conn, id);
                    return id;
                }
            }
        }
        throw new SQLException("Creating event failed, no ID obtained.");
    }

    private void initializeEventServices(Connection conn, int eventId) throws SQLException {
        String sql = "INSERT IGNORE INTO event_services (event_id, category, status) VALUES (?, ?, 'NOT_CONTACTED')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (VendorCategory cat : VendorCategory.values()) {
                ps.setInt(1, eventId);
                ps.setString(2, cat.name());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    public List<Event> findByWeddingId(int weddingId) throws SQLException {
        String sql = "SELECT event_id, wedding_id, event_name, event_date, allocated_budget, committed_amount "
                   + "FROM events WHERE wedding_id = ? ORDER BY event_date ASC, event_id ASC";
        List<Event> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, weddingId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapEventRow(rs));
                }
            }
        }
        return list;
    }

    public Event findById(int eventId) throws SQLException {
        String sql = "SELECT event_id, wedding_id, event_name, event_date, allocated_budget, committed_amount "
                   + "FROM events WHERE event_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapEventRow(rs);
                }
            }
        }
        return null;
    }

    public void updateAllocatedBudget(int eventId, BigDecimal allocatedBudget) throws SQLException {
        String sql = "UPDATE events SET allocated_budget = ? WHERE event_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, allocatedBudget);
            ps.setInt(2, eventId);
            ps.executeUpdate();
        }
    }

    public void moveBudget(int fromEventId, int toEventId, BigDecimal amount) throws SQLException {
        String deductSql = "UPDATE events SET allocated_budget = allocated_budget - ? WHERE event_id = ?";
        String addSql = "UPDATE events SET allocated_budget = allocated_budget + ? WHERE event_id = ?";
        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (PreparedStatement deductPs = conn.prepareStatement(deductSql);
                 PreparedStatement addPs = conn.prepareStatement(addSql)) {
                deductPs.setBigDecimal(1, amount);
                deductPs.setInt(2, fromEventId);
                deductPs.executeUpdate();

                addPs.setBigDecimal(1, amount);
                addPs.setInt(2, toEventId);
                addPs.executeUpdate();

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(oldAutoCommit);
            }
        }
    }

    public void addCommittedAmount(Connection conn, int eventId, BigDecimal amount) throws SQLException {
        String sql = "UPDATE events SET committed_amount = committed_amount + ? WHERE event_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, amount);
            ps.setInt(2, eventId);
            ps.executeUpdate();
        }
    }

    public void updateServiceStatus(int eventId, VendorCategory category, ServiceStatus status) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            updateServiceStatus(conn, eventId, category, status);
        }
    }

    public void updateServiceStatus(Connection conn, int eventId, VendorCategory category, ServiceStatus status) throws SQLException {
        String sql = "INSERT INTO event_services (event_id, category, status) VALUES (?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE status = VALUES(status)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            ps.setString(2, category.name());
            ps.setString(3, status.name());
            ps.executeUpdate();
        }
    }

    public List<EventService> findServicesByEventId(int eventId) throws SQLException {
        String sql = "SELECT event_service_id, event_id, category, status FROM event_services WHERE event_id = ? ORDER BY category";
        List<EventService> list = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    EventService es = new EventService();
                    es.setEventServiceId(rs.getInt("event_service_id"));
                    es.setEventId(rs.getInt("event_id"));
                    es.setCategory(VendorCategory.valueOf(rs.getString("category")));
                    es.setStatus(ServiceStatus.valueOf(rs.getString("status")));
                    list.add(es);
                }
            }
        }
        return list;
    }

    private Event mapEventRow(ResultSet rs) throws SQLException {
        Event e = new Event();
        e.setEventId(rs.getInt("event_id"));
        e.setWeddingId(rs.getInt("wedding_id"));
        e.setEventName(rs.getString("event_name"));
        e.setEventDate(rs.getDate("event_date"));
        e.setAllocatedBudget(rs.getBigDecimal("allocated_budget"));
        e.setCommittedAmount(rs.getBigDecimal("committed_amount"));
        return e;
    }
}
