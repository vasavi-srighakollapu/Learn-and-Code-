package com.wedding;

import com.wedding.dao.BookingDAO;
import com.wedding.dao.EventDAO;
import com.wedding.dao.MessageDAO;
import com.wedding.dao.QuotationDAO;
import com.wedding.dao.UserDAO;
import com.wedding.dao.WeddingDAO;
import com.wedding.exception.OverBudgetException;
import com.wedding.model.Booking;
import com.wedding.model.Conversation;
import com.wedding.model.Event;
import com.wedding.model.PricingType;
import com.wedding.model.Quotation;
import com.wedding.model.QuotationRequest;
import com.wedding.model.QuotationStatus;
import com.wedding.model.Role;
import com.wedding.model.ServiceStatus;
import com.wedding.model.User;
import com.wedding.model.VendorCategory;
import com.wedding.model.WeddingFamily;
import com.wedding.service.AuthService;
import com.wedding.service.QuotationBookingService;
import com.wedding.service.WeddingService;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AllTests {
    private static int passed = 0;

    public static void main(String[] args) {
        runAuthTests();
        runBudgetTests();
        runBookingTests();
        System.out.println("All " + passed + " tests passed!");
    }

    private static void runAuthTests() {
        InMemoryUserDAO userDAO = new InMemoryUserDAO();
        AuthService auth = new AuthService(userDAO);

        User created = auth.register("ananya", "secret123", Role.WEDDING_FAMILY);
        assertTrue(created.getUserId() > 0, "Registered user should get an ID");
        assertTrue(auth.login("ananya", "secret123").isPresent(), "Valid login should succeed");
        assertTrue(auth.login("ananya", "wrongpass").isEmpty(), "Wrong password should fail");
        assertTrue(auth.login("unknown", "secret123").isEmpty(), "Unknown user should fail");

        assertThrows(IllegalArgumentException.class,
                () -> auth.register("ananya", "otherpass", Role.VENDOR),
                "Duplicate username should be rejected");
        assertThrows(IllegalArgumentException.class,
                () -> auth.register("   ", "secret123", Role.VENDOR),
                "Blank username should be rejected");
        assertThrows(IllegalArgumentException.class,
                () -> auth.register("bob", "123", Role.VENDOR),
                "Short password should be rejected");
    }

    private static void runBudgetTests() {
        InMemoryEventDAO eventDAO = new InMemoryEventDAO();
        WeddingService weddingService = new WeddingService(new WeddingDAO(), eventDAO);

        WeddingFamily wedding = new WeddingFamily();
        wedding.setWeddingId(1);
        wedding.setTotalBudget(new BigDecimal("100000"));

        Event haldi = eventDAO.seedEvent(1, "Haldi", Date.valueOf("2026-02-10"), 150,
                new BigDecimal("20000"), new BigDecimal("10000"));
        Event sangeet = eventDAO.seedEvent(1, "Sangeet", Date.valueOf("2026-02-11"), 250,
                new BigDecimal("30000"), BigDecimal.ZERO);

        weddingService.setEventBudget(wedding, haldi.getEventId(), new BigDecimal("40000"));
        assertEquals(new BigDecimal("40000"), haldi.getAllocatedBudget(), "Haldi budget should update");

        assertThrows(IllegalArgumentException.class,
                () -> weddingService.setEventBudget(wedding, haldi.getEventId(), new BigDecimal("5000")),
                "Budget below committed amount should be rejected");

        assertThrows(IllegalArgumentException.class,
                () -> weddingService.setEventBudget(wedding, sangeet.getEventId(), new BigDecimal("70000")),
                "Total allocated exceeding wedding budget should be rejected");

        weddingService.moveBudget(1, haldi.getEventId(), sangeet.getEventId(), new BigDecimal("15000"));
        assertEquals(new BigDecimal("25000"), haldi.getAllocatedBudget(), "Source budget should decrease");
        assertEquals(new BigDecimal("45000"), sangeet.getAllocatedBudget(), "Target budget should increase");

        assertThrows(IllegalArgumentException.class,
                () -> weddingService.moveBudget(1, haldi.getEventId(), sangeet.getEventId(), new BigDecimal("20000")),
                "Moving more than uncommitted budget should be rejected");
        assertThrows(IllegalArgumentException.class,
                () -> weddingService.moveBudget(1, haldi.getEventId(), haldi.getEventId(), new BigDecimal("1000")),
                "Moving budget to same event should be rejected");
    }

    private static void runBookingTests() {
        InMemoryQuotationDAO quotationDAO = new InMemoryQuotationDAO();
        InMemoryBookingDAO bookingDAO = new InMemoryBookingDAO();
        InMemoryEventDAO eventDAO = new InMemoryEventDAO();
        InMemoryMessageDAO messageDAO = new InMemoryMessageDAO();

        QuotationBookingService service = new QuotationBookingService(
                quotationDAO, bookingDAO, eventDAO, messageDAO,
                tx -> {
                    try {
                        tx.execute(null);
                    } catch (SQLException e) {
                        throw new RuntimeException(e);
                    }
                });

        Event reception = eventDAO.seedEvent(1, "Reception", Date.valueOf("2026-02-12"), 200,
                new BigDecimal("50000"), BigDecimal.ZERO);

        Conversation conv1 = messageDAO.seedConversation(10, 1, 100, reception.getEventId(),
                VendorCategory.FOOD, 200);
        Quotation perPlateQuote = service.sendFinalQuotation(new QuotationRequest(
                100, conv1.getConversationId(), PricingType.PER_PLATE, new BigDecimal("300"),
                "Buffet", Date.valueOf(LocalDate.now().plusDays(10))));
        assertEquals(new BigDecimal("60000"), perPlateQuote.getTotalAmount(),
                "PER_PLATE total should multiply rate by shared guest count");
        assertEquals(ServiceStatus.QUOTE_RECEIVED, eventDAO.getStatus(reception.getEventId(), VendorCategory.FOOD),
                "Service status should become QUOTE_RECEIVED");

        perPlateQuote.setWeddingId(1);
        perPlateQuote.setEventId(reception.getEventId());
        perPlateQuote.setRequestedCategory(VendorCategory.FOOD);
        perPlateQuote.setVendorCategory(VendorCategory.FOOD);

        assertThrows(OverBudgetException.class,
                () -> service.acceptQuotation(1, perPlateQuote.getQuotationId()),
                "Exceeding event remaining budget should throw OverBudgetException");

        Conversation conv2 = messageDAO.seedConversation(11, 1, 101, reception.getEventId(),
                VendorCategory.DECORATION, 200);
        Quotation fixedQuote = service.sendFinalQuotation(new QuotationRequest(
                101, conv2.getConversationId(), PricingType.FIXED, new BigDecimal("25000"),
                "Stage decor", Date.valueOf(LocalDate.now().plusDays(10))));
        fixedQuote.setWeddingId(1);
        fixedQuote.setEventId(reception.getEventId());
        fixedQuote.setRequestedCategory(VendorCategory.DECORATION);
        fixedQuote.setVendorCategory(VendorCategory.DECORATION);

        service.acceptQuotation(1, fixedQuote.getQuotationId());
        assertEquals(QuotationStatus.ACCEPTED, fixedQuote.getStatus(), "Quotation should be ACCEPTED");
        assertEquals(1, bookingDAO.bookings.size(), "One booking should be created");
        assertEquals(new BigDecimal("25000"), reception.getCommittedAmount(), "Committed amount should increase");
        assertEquals(ServiceStatus.BOOKED, eventDAO.getStatus(reception.getEventId(), VendorCategory.DECORATION),
                "Service status should become BOOKED");

        service.acceptQuotationOverBudget(1, perPlateQuote.getQuotationId());
        assertEquals(QuotationStatus.ACCEPTED, perPlateQuote.getStatus(), "Over-budget override should accept");
        assertEquals(2, bookingDAO.bookings.size(), "Second booking should be created on override");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("Assertion failed: " + message);
        }
        passed++;
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError("Assertion failed: " + message + " (expected=" + expected + ", actual=" + actual + ")");
        }
        passed++;
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable t) {
            if (expectedType.isInstance(t)) {
                passed++;
                return;
            }
            throw new AssertionError("Expected " + expectedType.getSimpleName() + " but got "
                    + t.getClass().getSimpleName() + ": " + message);
        }
        throw new AssertionError("Expected " + expectedType.getSimpleName() + " to be thrown: " + message);
    }

    private static class InMemoryUserDAO extends UserDAO {
        private final Map<String, User> byUsername = new HashMap<>();
        private int nextId = 1;

        @Override
        public int createUser(User user) {
            user.setUserId(nextId++);
            byUsername.put(user.getUsername(), user);
            return user.getUserId();
        }

        @Override
        public Optional<User> findByUsername(String username) {
            return Optional.ofNullable(byUsername.get(username));
        }
    }

    private static class InMemoryEventDAO extends EventDAO {
        private final Map<Integer, Event> events = new HashMap<>();
        private final Map<String, ServiceStatus> statuses = new HashMap<>();
        private int nextId = 1;

        Event seedEvent(int weddingId, String name, Date date, int guestCount, BigDecimal allocated, BigDecimal committed) {
            Event e = new Event();
            e.setEventId(nextId++);
            e.setWeddingId(weddingId);
            e.setEventName(name);
            e.setEventDate(date);
            e.setGuestCount(guestCount);
            e.setAllocatedBudget(allocated);
            e.setCommittedAmount(committed);
            events.put(e.getEventId(), e);
            return e;
        }

        ServiceStatus getStatus(int eventId, VendorCategory category) {
            return statuses.get(eventId + ":" + category.name());
        }

        @Override
        public Optional<Event> findById(int eventId) {
            return Optional.ofNullable(events.get(eventId));
        }

        @Override
        public List<Event> findByWeddingId(int weddingId) {
            List<Event> result = new ArrayList<>();
            for (Event e : events.values()) {
                if (e.getWeddingId() == weddingId) {
                    result.add(e);
                }
            }
            return result;
        }

        @Override
        public void updateAllocatedBudget(int eventId, BigDecimal allocatedBudget) {
            events.get(eventId).setAllocatedBudget(allocatedBudget);
        }

        @Override
        public void moveBudget(int fromEventId, int toEventId, BigDecimal amount) {
            Event from = events.get(fromEventId);
            Event to = events.get(toEventId);
            from.setAllocatedBudget(from.getAllocatedBudget().subtract(amount));
            to.setAllocatedBudget(to.getAllocatedBudget().add(amount));
        }

        @Override
        public void addCommittedAmount(Connection conn, int eventId, BigDecimal amount) {
            Event e = events.get(eventId);
            e.setCommittedAmount(e.getCommittedAmount().add(amount));
        }

        @Override
        public void updateServiceStatus(int eventId, VendorCategory category, ServiceStatus status) {
            statuses.put(eventId + ":" + category.name(), status);
        }

        @Override
        public void updateServiceStatus(Connection conn, int eventId, VendorCategory category, ServiceStatus status) {
            updateServiceStatus(eventId, category, status);
        }
    }

    private static class InMemoryMessageDAO extends MessageDAO {
        private final Map<Integer, Conversation> conversations = new HashMap<>();

        Conversation seedConversation(int id, int weddingId, int vendorId, int eventId,
                                      VendorCategory category, int sharedGuests) {
            Conversation c = new Conversation();
            c.setConversationId(id);
            c.setWeddingId(weddingId);
            c.setVendorId(vendorId);
            c.setEventId(eventId);
            c.setServiceCategory(category);
            c.setSharedGuestCount(sharedGuests);
            conversations.put(id, c);
            return c;
        }

        @Override
        public Optional<Conversation> findConversationById(int conversationId) {
            return Optional.ofNullable(conversations.get(conversationId));
        }
    }

    private static class InMemoryQuotationDAO extends QuotationDAO {
        private final Map<Integer, Quotation> byId = new HashMap<>();
        private int nextId = 1;

        @Override
        public int createQuotation(Quotation quotation) {
            quotation.setQuotationId(nextId++);
            byId.put(quotation.getQuotationId(), quotation);
            return quotation.getQuotationId();
        }

        @Override
        public Optional<Quotation> findByConversationId(int conversationId) {
            return byId.values().stream().filter(q -> q.getConversationId() == conversationId).findFirst();
        }

        @Override
        public Optional<Quotation> findById(int quotationId) {
            return Optional.ofNullable(byId.get(quotationId));
        }

        @Override
        public void updateStatus(Connection conn, int quotationId, QuotationStatus status) {
            byId.get(quotationId).setStatus(status);
        }
    }

    private static class InMemoryBookingDAO extends BookingDAO {
        final List<Booking> bookings = new ArrayList<>();
        private int nextId = 1;

        @Override
        public int createBooking(Connection conn, Booking booking) {
            booking.setBookingId(nextId++);
            bookings.add(booking);
            return booking.getBookingId();
        }
    }
}
