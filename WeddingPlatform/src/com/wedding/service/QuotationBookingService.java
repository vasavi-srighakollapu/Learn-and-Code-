package com.wedding.service;

import com.wedding.dao.BookingDAO;
import com.wedding.dao.EventDAO;
import com.wedding.dao.MessageDAO;
import com.wedding.dao.QuotationDAO;
import com.wedding.exception.OverBudgetException;
import com.wedding.model.Booking;
import com.wedding.model.Conversation;
import com.wedding.model.Event;
import com.wedding.model.PricingType;
import com.wedding.model.Quotation;
import com.wedding.model.QuotationRequest;
import com.wedding.model.QuotationStatus;
import com.wedding.model.ServiceStatus;
import com.wedding.util.DBConnection;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

public class QuotationBookingService {
    private final QuotationDAO quotationDAO;
    private final BookingDAO bookingDAO;
    private final EventDAO eventDAO;
    private final MessageDAO messageDAO;
    private final Consumer<DBConnection.SqlTransaction> transactionRunner;

    public QuotationBookingService() {
        this(new QuotationDAO(), new BookingDAO(), new EventDAO(), new MessageDAO(), DBConnection::executeInTransaction);
    }

    public QuotationBookingService(QuotationDAO quotationDAO, BookingDAO bookingDAO,
                                   EventDAO eventDAO, MessageDAO messageDAO,
                                   Consumer<DBConnection.SqlTransaction> transactionRunner) {
        this.quotationDAO = quotationDAO;
        this.bookingDAO = bookingDAO;
        this.eventDAO = eventDAO;
        this.messageDAO = messageDAO;
        this.transactionRunner = transactionRunner;
    }

    public Quotation sendFinalQuotation(QuotationRequest request) {
        Conversation conversation = requireVendorConversation(request.vendorId(), request.conversationId());
        ensureNoExistingQuotation(request.conversationId());
        validateQuotationDetails(request);

        Quotation quotation = buildQuotation(request, conversation);
        quotationDAO.createQuotation(quotation);
        eventDAO.updateServiceStatus(
                conversation.getEventId(), conversation.getServiceCategory(), ServiceStatus.QUOTE_RECEIVED);
        return quotation;
    }

    public void acceptQuotation(int weddingId, int quotationId) {
        Quotation quotation = validatePendingQuotationForWedding(weddingId, quotationId);
        validateQuotationAcceptanceRules(quotation);
        Event event = eventDAO.findById(quotation.getEventId())
                .orElseThrow(() -> new IllegalStateException("Associated event not found."));
        if (event.getRemainingBudget().compareTo(quotation.getTotalAmount()) < 0) {
            throw new OverBudgetException(
                    "Accepting this quotation exceeds remaining budget for " + event.getEventName());
        }
        confirmQuotationBooking(weddingId, quotation);
    }

    public void acceptQuotationOverBudget(int weddingId, int quotationId) {
        Quotation quotation = validatePendingQuotationForWedding(weddingId, quotationId);
        validateQuotationAcceptanceRules(quotation);
        confirmQuotationBooking(weddingId, quotation);
    }

    public void rejectQuotation(int weddingId, int quotationId) {
        Quotation quotation = validatePendingQuotationForWedding(weddingId, quotationId);
        quotationDAO.updateStatus(quotationId, QuotationStatus.REJECTED);
        eventDAO.updateServiceStatus(quotation.getEventId(), quotation.getRequestedCategory(), ServiceStatus.REJECTED);
    }

    public List<Quotation> getQuotationsForWedding(int weddingId) {
        return quotationDAO.findByWeddingId(weddingId);
    }

    public List<Quotation> getQuotationsForVendor(int vendorId) {
        return quotationDAO.findByVendorId(vendorId);
    }

    public List<Booking> getBookingsForWedding(int weddingId) {
        return bookingDAO.findByWeddingId(weddingId);
    }

    public List<Booking> getBookingsForVendor(int vendorId) {
        return bookingDAO.findByVendorId(vendorId);
    }

    private Conversation requireVendorConversation(int vendorId, int conversationId) {
        return messageDAO.findConversationById(conversationId)
                .filter(conv -> conv.getVendorId() == vendorId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Only the vendor in this conversation can send its quotation."));
    }

    private void ensureNoExistingQuotation(int conversationId) {
        if (quotationDAO.findByConversationId(conversationId).isPresent()) {
            throw new IllegalStateException("A final quotation has already been sent for this enquiry.");
        }
    }

    private void validateQuotationDetails(QuotationRequest request) {
        if (request.rateOrAmount() == null || request.rateOrAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Quotation amount must be greater than zero.");
        }
        if (request.validUntil() == null || request.validUntil().toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Validity date cannot be in the past.");
        }
    }

    private Quotation buildQuotation(QuotationRequest request, Conversation conversation) {
        BigDecimal total = request.pricingType() == PricingType.PER_PLATE
                ? request.rateOrAmount().multiply(BigDecimal.valueOf(conversation.getSharedGuestCount()))
                : request.rateOrAmount();

        Quotation quotation = new Quotation();
        quotation.setConversationId(request.conversationId());
        quotation.setVendorId(request.vendorId());
        quotation.setPricingType(request.pricingType());
        quotation.setRateOrAmount(request.rateOrAmount());
        quotation.setTotalAmount(total);
        quotation.setInclusions(request.inclusions() == null ? "" : request.inclusions().trim());
        quotation.setValidUntil(request.validUntil());
        quotation.setStatus(QuotationStatus.PENDING);
        return quotation;
    }

    private Quotation validatePendingQuotationForWedding(int weddingId, int quotationId) {
        Quotation quotation = quotationDAO.findById(quotationId)
                .filter(q -> q.getWeddingId() == weddingId)
                .orElseThrow(() -> new IllegalArgumentException("Quotation not found."));
        if (quotation.getStatus() != QuotationStatus.PENDING) {
            throw new IllegalStateException("Quotation has already been " + quotation.getStatus().name() + ".");
        }
        return quotation;
    }

    private void validateQuotationAcceptanceRules(Quotation quotation) {
        if (quotation.getValidUntil().toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalStateException(
                    "Cannot accept an expired quotation (expired on " + quotation.getValidUntil() + ").");
        }
        if (quotation.getVendorCategory() != quotation.getRequestedCategory()) {
            throw new IllegalStateException(
                    "Quotation refused: vendor category (" + quotation.getVendorCategory()
                    + ") does not match requested service (" + quotation.getRequestedCategory() + ").");
        }
    }

    private void confirmQuotationBooking(int weddingId, Quotation quotation) {
        transactionRunner.accept(conn -> {
            quotationDAO.updateStatus(conn, quotation.getQuotationId(), QuotationStatus.ACCEPTED);
            bookingDAO.createBooking(conn, buildBooking(weddingId, quotation));
            eventDAO.addCommittedAmount(conn, quotation.getEventId(), quotation.getTotalAmount());
            eventDAO.updateServiceStatus(
                    conn, quotation.getEventId(), quotation.getRequestedCategory(), ServiceStatus.BOOKED);
        });
    }

    private Booking buildBooking(int weddingId, Quotation quotation) {
        Booking booking = new Booking();
        booking.setQuotationId(quotation.getQuotationId());
        booking.setEventId(quotation.getEventId());
        booking.setVendorId(quotation.getVendorId());
        booking.setWeddingId(weddingId);
        booking.setAmount(quotation.getTotalAmount());
        return booking;
    }
}
