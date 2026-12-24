package com.wedding.service;

import com.wedding.dao.BookingDAO;
import com.wedding.dao.EventDAO;
import com.wedding.dao.MessageDAO;
import com.wedding.dao.QuotationDAO;
import com.wedding.model.*;
import com.wedding.util.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class QuotationBookingService {
    private final QuotationDAO quotationDAO = new QuotationDAO();
    private final BookingDAO bookingDAO = new BookingDAO();
    private final EventDAO eventDAO = new EventDAO();
    private final MessageDAO messageDAO = new MessageDAO();

    public Quotation sendFinalQuotation(int vendorId, int conversationId, PricingType pricingType,
                                        BigDecimal rateOrAmount, String inclusions, Date validUntil) throws SQLException {
        Conversation conv = messageDAO.findConversationById(conversationId);
        if (conv == null || conv.getVendorId() != vendorId) {
            throw new IllegalArgumentException("Only the vendor in this conversation can send its quotation.");
        }
        if (quotationDAO.findByConversationId(conversationId) != null) {
            throw new IllegalStateException("A final quotation has already been sent for this enquiry.");
        }
        if (rateOrAmount == null || rateOrAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Quotation amount must be greater than zero.");
        }
        if (validUntil == null || validUntil.toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Validity date cannot be in the past.");
        }

        BigDecimal total = pricingType == PricingType.PER_PLATE
                ? rateOrAmount.multiply(BigDecimal.valueOf(conv.getSharedGuestCount()))
                : rateOrAmount;

        Quotation q = new Quotation();
        q.setConversationId(conversationId);
        q.setVendorId(vendorId);
        q.setPricingType(pricingType);
        q.setRateOrAmount(rateOrAmount);
        q.setTotalAmount(total);
        q.setInclusions(inclusions == null ? "" : inclusions.trim());
        q.setValidUntil(validUntil);
        q.setStatus(QuotationStatus.PENDING);

        quotationDAO.createQuotation(q);
        eventDAO.updateServiceStatus(conv.getEventId(), conv.getServiceCategory(), ServiceStatus.QUOTE_RECEIVED);
        return q;
    }

    public boolean isOverBudget(Quotation q) throws SQLException {
        Event event = eventDAO.findById(q.getEventId());
        return event != null && event.getRemainingBudget().compareTo(q.getTotalAmount()) < 0;
    }

    public void acceptQuotation(int weddingId, int quotationId, boolean allowOverBudget) throws SQLException {
        Quotation q = quotationDAO.findById(quotationId);
        if (q == null || q.getWeddingId() != weddingId) {
            throw new IllegalArgumentException("Quotation not found.");
        }
        if (q.getStatus() != QuotationStatus.PENDING) {
            throw new IllegalStateException("Quotation has already been " + q.getStatus().name() + ".");
        }
        if (q.getValidUntil().toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalStateException("Cannot accept an expired quotation (expired on " + q.getValidUntil() + ").");
        }
        if (q.getVendorCategory() != q.getRequestedCategory()) {
            throw new IllegalStateException(
                    "Quotation refused: vendor category (" + q.getVendorCategory()
                    + ") does not match requested service (" + q.getRequestedCategory() + ").");
        }
        Event event = eventDAO.findById(q.getEventId());
        if (event == null) {
            throw new IllegalStateException("Associated event not found.");
        }
        if (!allowOverBudget && event.getRemainingBudget().compareTo(q.getTotalAmount()) < 0) {
            throw new OverBudgetException("Accepting this quotation exceeds remaining budget for " + event.getEventName());
        }

        try (Connection conn = DBConnection.getConnection()) {
            boolean oldAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                quotationDAO.updateStatus(conn, quotationId, QuotationStatus.ACCEPTED);

                Booking booking = new Booking();
                booking.setQuotationId(quotationId);
                booking.setEventId(q.getEventId());
                booking.setVendorId(q.getVendorId());
                booking.setWeddingId(weddingId);
                booking.setAmount(q.getTotalAmount());
                bookingDAO.createBooking(conn, booking);

                eventDAO.addCommittedAmount(conn, q.getEventId(), q.getTotalAmount());
                eventDAO.updateServiceStatus(conn, q.getEventId(), q.getRequestedCategory(), ServiceStatus.BOOKED);

                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(oldAutoCommit);
            }
        }
    }

    public void rejectQuotation(int weddingId, int quotationId) throws SQLException {
        Quotation q = quotationDAO.findById(quotationId);
        if (q == null || q.getWeddingId() != weddingId) {
            throw new IllegalArgumentException("Quotation not found.");
        }
        if (q.getStatus() != QuotationStatus.PENDING) {
            throw new IllegalStateException("Quotation has already been " + q.getStatus().name() + ".");
        }
        quotationDAO.updateStatus(quotationId, QuotationStatus.REJECTED);
        eventDAO.updateServiceStatus(q.getEventId(), q.getRequestedCategory(), ServiceStatus.REJECTED);
    }

    public List<Quotation> getQuotationsForWedding(int weddingId) throws SQLException {
        return quotationDAO.findByWeddingId(weddingId);
    }

    public List<Quotation> getQuotationsForVendor(int vendorId) throws SQLException {
        return quotationDAO.findByVendorId(vendorId);
    }

    public List<Booking> getBookingsForWedding(int weddingId) throws SQLException {
        return bookingDAO.findByWeddingId(weddingId);
    }

    public List<Booking> getBookingsForVendor(int vendorId) throws SQLException {
        return bookingDAO.findByVendorId(vendorId);
    }

    public static class OverBudgetException extends RuntimeException {
        public OverBudgetException(String message) {
            super(message);
        }
    }
}
