package com.wedding.ui;

import com.wedding.exception.OverBudgetException;
import com.wedding.model.Booking;
import com.wedding.model.Conversation;
import com.wedding.model.EnquiryRequest;
import com.wedding.model.Event;
import com.wedding.model.EventService;
import com.wedding.model.Quotation;
import com.wedding.model.QuotationStatus;
import com.wedding.model.User;
import com.wedding.model.Vendor;
import com.wedding.model.VendorCategory;
import com.wedding.model.WeddingFamily;
import com.wedding.model.WeddingSetupRequest;
import com.wedding.service.EnquiryMessageService;
import com.wedding.service.QuotationBookingService;
import com.wedding.service.VendorService;
import com.wedding.service.WeddingService;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class FamilyController {
    private final ConsoleIO io;
    private final WeddingService weddingService;
    private final VendorService vendorService;
    private final EnquiryMessageService messageService;
    private final QuotationBookingService quotationService;
    private final ConversationView conversationView;

    public FamilyController(ConsoleIO io, WeddingService weddingService, VendorService vendorService,
                            EnquiryMessageService messageService, QuotationBookingService quotationService,
                            ConversationView conversationView) {
        this.io = io;
        this.weddingService = weddingService;
        this.vendorService = vendorService;
        this.messageService = messageService;
        this.quotationService = quotationService;
        this.conversationView = conversationView;
    }

    public void runSession(User user) {
        while (true) {
            Optional<WeddingFamily> weddingOpt = weddingService.getWeddingByUserId(user.getUserId());
            if (weddingOpt.isEmpty()) {
                if (!promptInitialSetup(user.getUserId())) {
                    return;
                }
                continue;
            }
            if (!handleDashboardMenu(user, weddingOpt.get())) {
                return;
            }
        }
    }

    private boolean promptInitialSetup(int userId) {
        System.out.println("\n--- Wedding Setup Required ---");
        System.out.println("1. Setup Wedding Details\n2. Logout");
        int choice = io.readInt("Choose option: ");
        if (choice == 1) {
            createInitialWedding(userId);
            return true;
        }
        return choice != 2;
    }

    private boolean handleDashboardMenu(User user, WeddingFamily wedding) {
        int unread = messageService.getUnreadCountForFamily(wedding.getWeddingId(), user.getUserId());
        long pendingQuotes = countPendingQuotations(wedding.getWeddingId());

        printDashboardMenu(wedding, unread, pendingQuotes);
        int choice = io.readInt("Choose option: ");
        try {
            switch (choice) {
                case 1 -> showDashboard(wedding);
                case 2 -> updateWeddingDetails(user.getUserId(), wedding);
                case 3 -> addCustomEvent(wedding);
                case 4 -> manageBudget(wedding);
                case 5 -> discoverAndEnquire(user, wedding);
                case 6 -> openMessageBox(user, wedding);
                case 7 -> reviewQuotations(wedding);
                case 8 -> showBookings(wedding);
                case 9 -> { return false; }
                default -> System.out.println("Invalid option.");
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
        return true;
    }

    private long countPendingQuotations(int weddingId) {
        return quotationService.getQuotationsForWedding(weddingId).stream()
                .filter(q -> q.getStatus() == QuotationStatus.PENDING)
                .count();
    }

    private void printDashboardMenu(WeddingFamily wedding, int unread, long pendingQuotes) {
        System.out.println("\n=== Family Dashboard: " + wedding.getFamilyName() + " ===");
        System.out.println("Alerts: " + unread + " unread message(s) | " + pendingQuotes + " pending quotation(s)");
        System.out.println("1. Event Dashboard & Budget Summary");
        System.out.println("2. Update Wedding Details");
        System.out.println("3. Add Custom Event");
        System.out.println("4. Budget Planning (Allocate / Move Budget)");
        System.out.println("5. Discover Vendors & Send Enquiry");
        System.out.println("6. Message Box (" + unread + " unread)");
        System.out.println("7. Review Quotations (" + pendingQuotes + " pending)");
        System.out.println("8. View Confirmed Bookings");
        System.out.println("9. Logout");
    }

    private void createInitialWedding(int userId) {
        String familyName = io.readLine("Family Name: ");
        Date weddingDate = io.readDate("Wedding Date (YYYY-MM-DD): ");
        String place = io.readLine("Place / Venue City: ");
        String location = io.readLine("Location / Address: ");
        int guestCount = io.readPositiveInt("Overall Wedding Guest Count: ");
        BigDecimal totalBudget = io.readBigDecimal("Total Wedding Budget: ");

        Map<String, Date> eventDates = new LinkedHashMap<>();
        Map<String, Integer> eventGuestCounts = new LinkedHashMap<>();
        System.out.println("\nEnter date and guest count for each event:");
        for (String eventName : WeddingService.DEFAULT_EVENTS) {
            eventDates.put(eventName, io.readDate(eventName + " Date (YYYY-MM-DD): "));
            eventGuestCounts.put(eventName, io.readPositiveInt(eventName + " Guest Count: "));
        }

        WeddingSetupRequest request = new WeddingSetupRequest(
                userId, familyName, weddingDate, place, location, guestCount, totalBudget, eventDates, eventGuestCounts);
        weddingService.setupWedding(request);
        System.out.println("Wedding details saved!");
    }

    private void updateWeddingDetails(int userId, WeddingFamily wedding) {
        String familyName = wedding.getFamilyName();
        Date weddingDate = wedding.getWeddingDate();
        String place = wedding.getPlace();
        String location = wedding.getLocation();
        int guestCount = wedding.getGuestCount();
        BigDecimal totalBudget = wedding.getTotalBudget();

        List<Event> events = weddingService.getEvents(wedding.getWeddingId());
        Map<String, Date> eventDates = new LinkedHashMap<>();
        Map<String, Integer> eventGuestCounts = new LinkedHashMap<>();
        for (Event event : events) {
            eventDates.put(event.getEventName(), event.getEventDate());
            eventGuestCounts.put(event.getEventName(), event.getGuestCount());
        }

        while (true) {
            System.out.println("\n--- Update Wedding Details ---");
            System.out.println("1. Family Name   : " + familyName);
            System.out.println("2. Wedding Date  : " + weddingDate);
            System.out.println("3. Place / City  : " + place);
            System.out.println("4. Location      : " + location);
            System.out.println("5. Guest Count   : " + guestCount);
            System.out.println("6. Total Budget  : " + totalBudget);
            System.out.println("7. Event Dates & Guest Counts");
            System.out.println("8. Save & Back");
            System.out.println("0. Back without saving");

            int choice = io.readInt("Choose option to modify (1-7), 8 to save, or 0 to cancel: ");
            switch (choice) {
                case 1 -> familyName = io.readLine("New Family Name: ");
                case 2 -> weddingDate = io.readDate("New Wedding Date (YYYY-MM-DD): ");
                case 3 -> place = io.readLine("New Place / Venue City: ");
                case 4 -> location = io.readLine("New Location / Address: ");
                case 5 -> guestCount = io.readPositiveInt("New Guest Count: ");
                case 6 -> totalBudget = io.readBigDecimal("New Total Wedding Budget: ");
                case 7 -> editEventDetails(events, eventDates, eventGuestCounts);
                case 8 -> {
                    weddingService.setupWedding(new WeddingSetupRequest(
                            userId, familyName, weddingDate, place, location, guestCount, totalBudget,
                            eventDates, eventGuestCounts));
                    System.out.println("Wedding details saved!");
                    return;
                }
                case 0 -> { return; }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private void editEventDetails(List<Event> events, Map<String, Date> eventDates, Map<String, Integer> eventGuestCounts) {
        if (events.isEmpty()) {
            System.out.println("No events found.");
            return;
        }
        while (true) {
            System.out.println("\nSelect event to update date & guest count:");
            for (int i = 0; i < events.size(); i++) {
                String name = events.get(i).getEventName();
                System.out.printf("%d. %s (%s, %d guests)%n", i + 1, name, eventDates.get(name), eventGuestCounts.get(name));
            }
            System.out.println("0. Done");
            int index = io.readInt("Event number: ") - 1;
            if (index == -1) {
                return;
            }
            if (index < 0 || index >= events.size()) {
                System.out.println("Invalid event.");
                continue;
            }
            String eventName = events.get(index).getEventName();
            eventDates.put(eventName, io.readDate("New " + eventName + " Date (YYYY-MM-DD): "));
            eventGuestCounts.put(eventName, io.readPositiveInt("New " + eventName + " Guest Count: "));
        }
    }

    private void addCustomEvent(WeddingFamily wedding) {
        String name = io.readLine("Event Name: ");
        Date date = io.readDate("Event Date (YYYY-MM-DD): ");
        int guests = io.readPositiveInt("Event Guest Count: ");
        weddingService.addEvent(wedding.getWeddingId(), name, date, guests);
        System.out.println("Event '" + name + "' added.");
    }

    private void showDashboard(WeddingFamily wedding) {
        List<Event> events = weddingService.getEvents(wedding.getWeddingId());
        BigDecimal unallocated = weddingService.getRemainingToAllocate(wedding);
        System.out.println("\n--- Wedding Budget Overview ---");
        System.out.printf("Total Budget: %s | Unallocated: %s | Guests: %d%n",
                wedding.getTotalBudget(), unallocated, wedding.getGuestCount());

        for (Event event : events) {
            printEventSummary(event);
        }
    }

    private void printEventSummary(Event event) {
        System.out.printf("%n[%s] (%s | Guests: %d) | Budget: %s | Committed: %s | Remaining: %s | Usage: %.2f%%%n",
                event.getEventName(), event.getEventDate(), event.getGuestCount(), event.getAllocatedBudget(),
                event.getCommittedAmount(), event.getRemainingBudget(), event.getUtilizationPercentage());
        List<EventService> services = weddingService.getEventServices(event.getEventId());
        StringBuilder summary = new StringBuilder("  Services: ");
        for (EventService service : services) {
            summary.append(service.getCategory()).append("=").append(service.getStatus()).append("  ");
        }
        System.out.println(summary);
    }

    private void manageBudget(WeddingFamily wedding) {
        while (true) {
            List<Event> events = weddingService.getEvents(wedding.getWeddingId());
            printBudgetOverview(wedding, events);

            System.out.println("1. Set Event Budget\n2. Move Budget Between Events\n3. Back");
            int choice = io.readInt("Choose option: ");
            if (choice == 3) {
                return;
            }
            if (choice != 1 && choice != 2) {
                System.out.println("Invalid option.");
                continue;
            }

            try {
                if (choice == 1) {
                    setSingleEventBudget(wedding, events);
                } else {
                    moveBudgetBetweenEvents(wedding, events);
                }
            } catch (IllegalArgumentException e) {
                System.out.println("Error: " + e.getMessage());
            }

            if (!io.readYesNo("Do you want to update any other events? (y/n): ")) {
                return;
            }
        }
    }

    private void printBudgetOverview(WeddingFamily wedding, List<Event> events) {
        System.out.println("\nRemaining to allocate: " + weddingService.getRemainingToAllocate(wedding));
        for (int i = 0; i < events.size(); i++) {
            Event event = events.get(i);
            System.out.printf("%d. %s | Budget: %s | Committed: %s | Uncommitted: %s%n",
                    i + 1, event.getEventName(), event.getAllocatedBudget(),
                    event.getCommittedAmount(), event.getRemainingBudget());
        }
    }

    private void setSingleEventBudget(WeddingFamily wedding, List<Event> events) {
        int index = io.readInt("Select event number: ") - 1;
        if (index < 0 || index >= events.size()) {
            System.out.println("Invalid event.");
            return;
        }
        Event target = events.get(index);
        BigDecimal amount = io.readBigDecimal("New budget for " + target.getEventName() + ": ");
        weddingService.setEventBudget(wedding, target.getEventId(), amount);
        System.out.println("Budget updated.");
    }

    private void moveBudgetBetweenEvents(WeddingFamily wedding, List<Event> events) {
        int fromIndex = io.readInt("Move FROM event number: ") - 1;
        int toIndex = io.readInt("Move TO event number: ") - 1;
        if (fromIndex < 0 || fromIndex >= events.size() || toIndex < 0 || toIndex >= events.size()) {
            System.out.println("Invalid event selection.");
            return;
        }
        BigDecimal amount = io.readBigDecimal("Amount to move: ");
        weddingService.moveBudget(wedding.getWeddingId(),
                events.get(fromIndex).getEventId(), events.get(toIndex).getEventId(), amount);
        System.out.println("Budget moved successfully.");
    }

    private void discoverAndEnquire(User user, WeddingFamily wedding) {
        Optional<Event> selectedEvent = selectEvent(wedding.getWeddingId());
        if (selectedEvent.isEmpty()) {
            return;
        }
        VendorCategory category = io.readCategory();
        Optional<Vendor> selectedVendor = selectVendorInCategory(category, selectedEvent.get().getEventDate());
        if (selectedVendor.isEmpty()) {
            return;
        }
        Vendor vendor = selectedVendor.get();
        printVendorProfile(vendor);

        if (!io.readYesNo("Send enquiry to this vendor? (y/n): ")) {
            return;
        }
        Event event = selectedEvent.get();
        boolean shareBudget = io.readYesNo("Share event budget (" + event.getAllocatedBudget() + ") with vendor? (y/n): ");
        String message = io.readLine("Enquiry message: ");
        messageService.sendEnquiry(new EnquiryRequest(
                wedding, event, vendor, category, shareBudget, user.getUserId(), message));
        System.out.println("Enquiry sent! Service status updated to ENQUIRY_SENT.");
    }

    private Optional<Event> selectEvent(int weddingId) {
        List<Event> events = weddingService.getEvents(weddingId);
        System.out.println("\nSelect Event:");
        for (int i = 0; i < events.size(); i++) {
            System.out.printf("%d. %s (%s)%n", i + 1, events.get(i).getEventName(), events.get(i).getEventDate());
        }
        int index = io.readInt("Event number: ") - 1;
        if (index < 0 || index >= events.size()) {
            System.out.println("Invalid event.");
            return Optional.empty();
        }
        return Optional.of(events.get(index));
    }

    private Optional<Vendor> selectVendorInCategory(VendorCategory category, Date eventDate) {
        List<Vendor> vendors = vendorService.discoverAvailableByCategory(category, eventDate);
        if (vendors.isEmpty()) {
            System.out.println("No available vendors in category " + category + " on " + eventDate);
            return Optional.empty();
        }
        for (int i = 0; i < vendors.size(); i++) {
            Vendor vendor = vendors.get(i);
            System.out.printf("%d. %s | %s | Price: %s - %s%n",
                    i + 1, vendor.getBusinessName(), vendor.getCityArea(),
                    vendor.getMinPrice(), vendor.getMaxPrice());
        }
        int index = io.readInt("Select vendor number to view profile (0 to cancel): ") - 1;
        if (index < 0 || index >= vendors.size()) {
            return Optional.empty();
        }
        return Optional.of(vendors.get(index));
    }

    private void printVendorProfile(Vendor vendor) {
        System.out.println("\n--- Vendor Profile ---");
        System.out.println("Business: " + vendor.getBusinessName());
        System.out.println("Category: " + vendor.getCategory());
        System.out.println("Services: " + vendor.getServicesOffered());
        System.out.println("Price Range: " + vendor.getMinPrice() + " - " + vendor.getMaxPrice());
        System.out.println("City/Area: " + vendor.getCityArea());
        System.out.println("Contact: " + vendor.getPhone() + " | " + vendor.getEmail());
    }

    private void openMessageBox(User user, WeddingFamily wedding) {
        List<Conversation> conversations = messageService.getFamilyConversations(wedding.getWeddingId(), user.getUserId());
        conversationView.openFamilyInbox(user, conversations);
    }

    private void reviewQuotations(WeddingFamily wedding) {
        List<Quotation> quotations = quotationService.getQuotationsForWedding(wedding.getWeddingId());
        if (quotations.isEmpty()) {
            System.out.println("No quotations received yet.");
            return;
        }
        printQuotations(quotations);
        int index = io.readInt("Select quotation number to act on (0 to back): ") - 1;
        if (index < 0 || index >= quotations.size()) {
            return;
        }
        handleQuotationAction(wedding, quotations.get(index));
    }

    private void printQuotations(List<Quotation> quotations) {
        for (int i = 0; i < quotations.size(); i++) {
            Quotation q = quotations.get(i);
            System.out.printf("%d. [%s] %s (%s) | Event: %s | Type: %s | Total: %s | Valid Until: %s%n   Inclusions: %s%n",
                    i + 1, q.getStatus(), q.getVendorName(), q.getVendorCategory(),
                    q.getEventName(), q.getPricingType(), q.getTotalAmount(), q.getValidUntil(), q.getInclusions());
        }
    }

    private void handleQuotationAction(WeddingFamily wedding, Quotation selected) {
        if (selected.getStatus() != QuotationStatus.PENDING) {
            System.out.println("Quotation is already " + selected.getStatus());
            return;
        }
        System.out.println("1. Accept Quotation\n2. Reject Quotation\n3. Back");
        int action = io.readInt("Action: ");
        if (action == 1) {
            acceptQuotationWithBudgetPrompt(wedding, selected);
        } else if (action == 2) {
            quotationService.rejectQuotation(wedding.getWeddingId(), selected.getQuotationId());
            System.out.println("Quotation rejected.");
        }
    }

    private void acceptQuotationWithBudgetPrompt(WeddingFamily wedding, Quotation selected) {
        try {
            quotationService.acceptQuotation(wedding.getWeddingId(), selected.getQuotationId());
            System.out.println("Quotation accepted and booking confirmed!");
        } catch (OverBudgetException obe) {
            System.out.println("ALERT: " + obe.getMessage());
            System.out.println("1. Keep it (accept over-budget)\n2. Move budget from another event\n3. Cancel acceptance");
            int overChoice = io.readInt("Choose: ");
            if (overChoice == 1) {
                quotationService.acceptQuotationOverBudget(wedding.getWeddingId(), selected.getQuotationId());
                System.out.println("Quotation accepted (over budget) and booking confirmed!");
            } else if (overChoice == 2) {
                manageBudget(wedding);
            } else {
                System.out.println("Acceptance cancelled.");
            }
        }
    }

    private void showBookings(WeddingFamily wedding) {
        List<Booking> bookings = quotationService.getBookingsForWedding(wedding.getWeddingId());
        if (bookings.isEmpty()) {
            System.out.println("No confirmed bookings yet.");
            return;
        }
        System.out.println("\n--- Confirmed Bookings ---");
        for (Booking booking : bookings) {
            System.out.printf("Booking #%d | %s (%s) | Vendor: %s (%s) | Amount: %s%n",
                    booking.getBookingId(), booking.getEventName(), booking.getEventDate(),
                    booking.getVendorName(), booking.getCategory(), booking.getAmount());
        }
    }
}
