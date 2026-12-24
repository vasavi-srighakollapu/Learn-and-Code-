package com.wedding;

import com.wedding.model.*;
import com.wedding.service.*;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final Scanner SCANNER = new Scanner(System.in);

    private static final AuthService authService = new AuthService();
    private static final WeddingService weddingService = new WeddingService();
    private static final VendorService vendorService = new VendorService();
    private static final EnquiryMessageService messageService = new EnquiryMessageService();
    private static final QuotationBookingService quotationService = new QuotationBookingService();

    public static void main(String[] args) {
        System.out.println("====================================================");
        System.out.println("  Wedding Planning Platform for Families & Vendors  ");
        System.out.println("====================================================");

        while (true) {
            System.out.println("\n1. Login\n2. Register\n3. Exit");
            int choice = readInt("Choose option: ");
            try {
                switch (choice) {
                    case 1 -> handleLogin();
                    case 2 -> handleRegister();
                    case 3 -> {
                        System.out.println("Goodbye!");
                        return;
                    }
                    default -> System.out.println("Invalid option.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void handleLogin() throws SQLException {
        String username = readLine("Username: ");
        String password = readLine("Password: ");
        User user = authService.login(username, password);
        if (user == null) {
            System.out.println("Invalid username or password.");
            return;
        }
        System.out.println("Welcome, " + user.getUsername() + " (" + user.getRole() + ")");
        if (user.getRole() == Role.WEDDING_FAMILY) {
            runFamilySession(user);
        } else {
            runVendorSession(user);
        }
    }

    private static void handleRegister() throws SQLException {
        String username = readLine("Choose username: ");
        String password = readLine("Choose password (min 4 chars): ");
        System.out.println("Select Role:\n1. Wedding Family\n2. Vendor");
        int roleChoice = readInt("Role: ");
        Role role = switch (roleChoice) {
            case 1 -> Role.WEDDING_FAMILY;
            case 2 -> Role.VENDOR;
            default -> throw new IllegalArgumentException("Invalid role selection.");
        };
        authService.register(username, password, role);
        System.out.println("Registration successful! Please login.");
    }

    // ==================== WEDDING FAMILY FLOW ====================

    private static void runFamilySession(User user) throws SQLException {
        while (true) {
            WeddingFamily wedding = weddingService.getWeddingByUserId(user.getUserId());
            if (wedding == null) {
                System.out.println("\n--- Wedding Setup Required ---");
                System.out.println("1. Setup Wedding Details\n2. Logout");
                int c = readInt("Choose option: ");
                if (c == 1) {
                    setupOrUpdateWedding(user.getUserId());
                } else if (c == 2) {
                    return;
                }
                continue;
            }

            int unread = messageService.getUnreadCountForFamily(wedding.getWeddingId(), user.getUserId());
            long pendingQuotes = quotationService.getQuotationsForWedding(wedding.getWeddingId()).stream()
                    .filter(q -> q.getStatus() == QuotationStatus.PENDING)
                    .count();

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

            int choice = readInt("Choose option: ");
            try {
                switch (choice) {
                    case 1 -> showFamilyDashboard(wedding);
                    case 2 -> setupOrUpdateWedding(user.getUserId());
                    case 3 -> addCustomEvent(wedding);
                    case 4 -> manageBudget(wedding);
                    case 5 -> discoverAndEnquire(user, wedding);
                    case 6 -> familyMessageBox(user, wedding);
                    case 7 -> reviewQuotations(wedding);
                    case 8 -> showFamilyBookings(wedding);
                    case 9 -> { return; }
                    default -> System.out.println("Invalid option.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void setupOrUpdateWedding(int userId) throws SQLException {
        String familyName = readLine("Family Name: ");
        Date weddingDate = readDate("Wedding Date (YYYY-MM-DD): ");
        String place = readLine("Place / Venue City: ");
        String location = readLine("Location / Address: ");
        int guests = readInt("Guest Count: ");
        BigDecimal totalBudget = readBigDecimal("Total Wedding Budget: ");
        weddingService.setupWedding(userId, familyName, weddingDate, place, location, guests, totalBudget);
        System.out.println("Wedding details saved!");
    }

    private static void addCustomEvent(WeddingFamily wedding) throws SQLException {
        String name = readLine("Event Name: ");
        Date date = readDate("Event Date (YYYY-MM-DD): ");
        weddingService.addEvent(wedding.getWeddingId(), name, date);
        System.out.println("Event '" + name + "' added.");
    }

    private static void showFamilyDashboard(WeddingFamily wedding) throws SQLException {
        List<Event> events = weddingService.getEvents(wedding.getWeddingId());
        BigDecimal unallocated = weddingService.getRemainingToAllocate(wedding);
        System.out.println("\n--- Wedding Budget Overview ---");
        System.out.printf("Total Budget: %s | Unallocated: %s | Guests: %d%n",
                wedding.getTotalBudget(), unallocated, wedding.getGuestCount());

        for (Event e : events) {
            System.out.printf("%n[%s] (%s) | Budget: %s | Committed: %s | Remaining: %s | Usage: %.2f%%%n",
                    e.getEventName(), e.getEventDate(), e.getAllocatedBudget(),
                    e.getCommittedAmount(), e.getRemainingBudget(), e.getUtilizationPercentage());
            List<EventService> services = weddingService.getEventServices(e.getEventId());
            StringBuilder sb = new StringBuilder("  Services: ");
            for (EventService es : services) {
                sb.append(es.getCategory()).append("=").append(es.getStatus()).append("  ");
            }
            System.out.println(sb);
        }
    }

    private static void manageBudget(WeddingFamily wedding) throws SQLException {
        List<Event> events = weddingService.getEvents(wedding.getWeddingId());
        System.out.println("\nRemaining to allocate: " + weddingService.getRemainingToAllocate(wedding));
        for (int i = 0; i < events.size(); i++) {
            Event e = events.get(i);
            System.out.printf("%d. %s | Budget: %s | Committed: %s | Uncommitted: %s%n",
                    i + 1, e.getEventName(), e.getAllocatedBudget(), e.getCommittedAmount(), e.getRemainingBudget());
        }
        System.out.println("1. Set Event Budget\n2. Move Budget Between Events\n3. Back");
        int c = readInt("Choose option: ");
        if (c == 1) {
            int idx = readInt("Select event number: ") - 1;
            if (idx < 0 || idx >= events.size()) {
                System.out.println("Invalid event.");
                return;
            }
            BigDecimal amount = readBigDecimal("New budget for " + events.get(idx).getEventName() + ": ");
            weddingService.setEventBudget(wedding, events.get(idx).getEventId(), amount);
            System.out.println("Budget updated.");
        } else if (c == 2) {
            int fromIdx = readInt("Move FROM event number: ") - 1;
            int toIdx = readInt("Move TO event number: ") - 1;
            if (fromIdx < 0 || fromIdx >= events.size() || toIdx < 0 || toIdx >= events.size()) {
                System.out.println("Invalid event selection.");
                return;
            }
            BigDecimal amount = readBigDecimal("Amount to move: ");
            weddingService.moveBudget(wedding.getWeddingId(),
                    events.get(fromIdx).getEventId(), events.get(toIdx).getEventId(), amount);
            System.out.println("Budget moved successfully.");
        }
    }

    private static void discoverAndEnquire(User user, WeddingFamily wedding) throws SQLException {
        List<Event> events = weddingService.getEvents(wedding.getWeddingId());
        System.out.println("\nSelect Event:");
        for (int i = 0; i < events.size(); i++) {
            System.out.printf("%d. %s (%s)%n", i + 1, events.get(i).getEventName(), events.get(i).getEventDate());
        }
        int eIdx = readInt("Event number: ") - 1;
        if (eIdx < 0 || eIdx >= events.size()) {
            System.out.println("Invalid event.");
            return;
        }
        Event event = events.get(eIdx);

        VendorCategory category = readCategory();
        List<Vendor> vendors = vendorService.discoverByCategory(category);
        if (vendors.isEmpty()) {
            System.out.println("No vendors registered in category " + category);
            return;
        }
        for (int i = 0; i < vendors.size(); i++) {
            Vendor v = vendors.get(i);
            System.out.printf("%d. %s | %s | Price: %s - %s%n",
                    i + 1, v.getBusinessName(), v.getCityArea(), v.getMinPrice(), v.getMaxPrice());
        }
        int vIdx = readInt("Select vendor number to view profile (0 to cancel): ") - 1;
        if (vIdx < 0 || vIdx >= vendors.size()) {
            return;
        }
        Vendor vendor = vendors.get(vIdx);
        System.out.println("\n--- Vendor Profile ---");
        System.out.println("Business: " + vendor.getBusinessName());
        System.out.println("Category: " + vendor.getCategory());
        System.out.println("Services: " + vendor.getServicesOffered());
        System.out.println("Price Range: " + vendor.getMinPrice() + " - " + vendor.getMaxPrice());
        System.out.println("City/Area: " + vendor.getCityArea());
        System.out.println("Contact: " + vendor.getPhone() + " | " + vendor.getEmail());

        String send = readLine("Send enquiry to this vendor? (y/n): ");
        if (!send.equalsIgnoreCase("y")) {
            return;
        }
        String shareBudget = readLine("Share event budget (" + event.getAllocatedBudget() + ") with vendor? (y/n): ");
        String msg = readLine("Enquiry message: ");
        messageService.sendEnquiry(wedding, event, vendor, category,
                shareBudget.equalsIgnoreCase("y"), user.getUserId(), msg);
        System.out.println("Enquiry sent! Service status updated to ENQUIRY_SENT.");
    }

    private static void familyMessageBox(User user, WeddingFamily wedding) throws SQLException {
        List<Conversation> convs = messageService.getFamilyConversations(wedding.getWeddingId(), user.getUserId());
        openAndReplyConversation(user, convs, false);
    }

    private static void reviewQuotations(WeddingFamily wedding) throws SQLException {
        List<Quotation> quotes = quotationService.getQuotationsForWedding(wedding.getWeddingId());
        if (quotes.isEmpty()) {
            System.out.println("No quotations received yet.");
            return;
        }
        for (int i = 0; i < quotes.size(); i++) {
            Quotation q = quotes.get(i);
            System.out.printf("%d. [%s] %s (%s) | Event: %s | Type: %s | Total: %s | Valid Until: %s%n   Inclusions: %s%n",
                    i + 1, q.getStatus(), q.getVendorName(), q.getVendorCategory(),
                    q.getEventName(), q.getPricingType(), q.getTotalAmount(), q.getValidUntil(), q.getInclusions());
        }
        int idx = readInt("Select quotation number to act on (0 to back): ") - 1;
        if (idx < 0 || idx >= quotes.size()) {
            return;
        }
        Quotation selected = quotes.get(idx);
        if (selected.getStatus() != QuotationStatus.PENDING) {
            System.out.println("Quotation is already " + selected.getStatus());
            return;
        }
        System.out.println("1. Accept Quotation\n2. Reject Quotation\n3. Back");
        int action = readInt("Action: ");
        if (action == 1) {
            try {
                quotationService.acceptQuotation(wedding.getWeddingId(), selected.getQuotationId(), false);
                System.out.println("Quotation accepted and booking confirmed!");
            } catch (QuotationBookingService.OverBudgetException obe) {
                System.out.println("ALERT: " + obe.getMessage());
                System.out.println("1. Keep it (accept over-budget)\n2. Move budget from another event\n3. Cancel acceptance");
                int overChoice = readInt("Choose: ");
                if (overChoice == 1) {
                    quotationService.acceptQuotation(wedding.getWeddingId(), selected.getQuotationId(), true);
                    System.out.println("Quotation accepted (over budget) and booking confirmed!");
                } else if (overChoice == 2) {
                    manageBudget(wedding);
                } else {
                    System.out.println("Acceptance cancelled.");
                }
            }
        } else if (action == 2) {
            quotationService.rejectQuotation(wedding.getWeddingId(), selected.getQuotationId());
            System.out.println("Quotation rejected.");
        }
    }

    private static void showFamilyBookings(WeddingFamily wedding) throws SQLException {
        List<Booking> bookings = quotationService.getBookingsForWedding(wedding.getWeddingId());
        if (bookings.isEmpty()) {
            System.out.println("No confirmed bookings yet.");
            return;
        }
        System.out.println("\n--- Confirmed Bookings ---");
        for (Booking b : bookings) {
            System.out.printf("Booking #%d | %s (%s) | Vendor: %s (%s) | Amount: %s%n",
                    b.getBookingId(), b.getEventName(), b.getEventDate(),
                    b.getVendorName(), b.getCategory(), b.getAmount());
        }
    }

    // ==================== VENDOR FLOW ====================

    private static void runVendorSession(User user) throws SQLException {
        while (true) {
            Vendor vendor = vendorService.getByUserId(user.getUserId());
            if (vendor == null) {
                System.out.println("\n--- Vendor Profile Setup Required ---");
                System.out.println("1. Create Vendor Profile\n2. Logout");
                int c = readInt("Choose option: ");
                if (c == 1) {
                    saveVendorProfile(user.getUserId());
                } else if (c == 2) {
                    return;
                }
                continue;
            }

            int unread = messageService.getUnreadCountForVendor(vendor.getVendorId(), user.getUserId());
            int quoteCount = quotationService.getQuotationsForVendor(vendor.getVendorId()).size();
            int bookingCount = quotationService.getBookingsForVendor(vendor.getVendorId()).size();

            System.out.println("\n=== Vendor Dashboard: " + vendor.getBusinessName() + " (" + vendor.getCategory() + ") ===");
            System.out.println("Alerts: " + unread + " unread enquiry/message(s) | " + quoteCount + " quotation(s) sent | " + bookingCount + " booking(s)");
            System.out.println("1. View / Update Business Profile");
            System.out.println("2. Enquiries & Message Box (" + unread + " unread)");
            System.out.println("3. Send Final Quotation");
            System.out.println("4. View Quotations Sent");
            System.out.println("5. My Bookings");
            System.out.println("6. Logout");

            int choice = readInt("Choose option: ");
            try {
                switch (choice) {
                    case 1 -> manageVendorProfile(user.getUserId(), vendor);
                    case 2 -> {
                        List<Conversation> convs = messageService.getVendorConversations(vendor.getVendorId(), user.getUserId());
                        openAndReplyConversation(user, convs, true);
                    }
                    case 3 -> sendVendorQuotation(user, vendor);
                    case 4 -> showVendorQuotations(vendor);
                    case 5 -> showVendorBookings(vendor);
                    case 6 -> { return; }
                    default -> System.out.println("Invalid option.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void manageVendorProfile(int userId, Vendor v) throws SQLException {
        System.out.println("\n--- My Vendor Profile ---");
        System.out.println("Business: " + v.getBusinessName() + " | Category: " + v.getCategory());
        System.out.println("Services: " + v.getServicesOffered());
        System.out.println("Price Range: " + v.getMinPrice() + " - " + v.getMaxPrice());
        System.out.println("City/Area: " + v.getCityArea() + " | Contact: " + v.getPhone() + ", " + v.getEmail());
        String upd = readLine("Update profile? (y/n): ");
        if (upd.equalsIgnoreCase("y")) {
            saveVendorProfile(userId);
        }
    }

    private static void saveVendorProfile(int userId) throws SQLException {
        String name = readLine("Business Name: ");
        VendorCategory cat = readCategory();
        String services = readLine("Services Offered: ");
        BigDecimal minP = readBigDecimal("Minimum Price: ");
        BigDecimal maxP = readBigDecimal("Maximum Price: ");
        String city = readLine("City / Area: ");
        String phone = readLine("Phone: ");
        String email = readLine("Email: ");
        vendorService.saveProfile(userId, name, cat, services, minP, maxP, city, phone, email);
        System.out.println("Vendor profile saved!");
    }

    private static void sendVendorQuotation(User user, Vendor vendor) throws SQLException {
        List<Conversation> convs = messageService.getVendorConversations(vendor.getVendorId(), user.getUserId());
        if (convs.isEmpty()) {
            System.out.println("No enquiries available to quote.");
            return;
        }
        for (int i = 0; i < convs.size(); i++) {
            Conversation c = convs.get(i);
            System.out.printf("%d. Family: %s | Event: %s (%s) | Guests: %d | Shared Budget: %s%n",
                    i + 1, c.getFamilyName(), c.getEventName(), c.getEventDate(),
                    c.getSharedGuestCount(), c.getSharedEventBudget() == null ? "Not shared" : c.getSharedEventBudget());
        }
        int idx = readInt("Select enquiry number (0 to cancel): ") - 1;
        if (idx < 0 || idx >= convs.size()) {
            return;
        }
        Conversation conv = convs.get(idx);
        System.out.println("Pricing Type:\n1. FIXED\n2. PER_PLATE (multiplied by " + conv.getSharedGuestCount() + " guests)");
        int pChoice = readInt("Choose: ");
        PricingType pricingType = pChoice == 2 ? PricingType.PER_PLATE : PricingType.FIXED;
        BigDecimal amount = readBigDecimal(pricingType == PricingType.PER_PLATE ? "Per-plate rate: " : "Fixed amount: ");
        String inclusions = readLine("Inclusions: ");
        Date validUntil = readDate("Valid Until (YYYY-MM-DD): ");
        Quotation q = quotationService.sendFinalQuotation(
                vendor.getVendorId(), conv.getConversationId(), pricingType, amount, inclusions, validUntil);
        System.out.println("Final quotation sent! Total calculated amount: " + q.getTotalAmount());
    }

    private static void showVendorQuotations(Vendor vendor) throws SQLException {
        List<Quotation> quotes = quotationService.getQuotationsForVendor(vendor.getVendorId());
        if (quotes.isEmpty()) {
            System.out.println("No quotations sent yet.");
            return;
        }
        for (Quotation q : quotes) {
            System.out.printf("[%s] Family: %s | Event: %s | Type: %s | Total: %s | Valid: %s%n",
                    q.getStatus(), q.getFamilyName(), q.getEventName(), q.getPricingType(), q.getTotalAmount(), q.getValidUntil());
        }
    }

    private static void showVendorBookings(Vendor vendor) throws SQLException {
        List<Booking> bookings = quotationService.getBookingsForVendor(vendor.getVendorId());
        if (bookings.isEmpty()) {
            System.out.println("No confirmed bookings yet.");
            return;
        }
        System.out.println("\n--- My Bookings ---");
        for (Booking b : bookings) {
            System.out.printf("Booking #%d | Family: %s | Event: %s (%s) | Amount: %s%n",
                    b.getBookingId(), b.getFamilyName(), b.getEventName(), b.getEventDate(), b.getAmount());
        }
    }

    // ==================== SHARED HELPERS ====================

    private static void openAndReplyConversation(User user, List<Conversation> convs, boolean isVendor) throws SQLException {
        if (convs.isEmpty()) {
            System.out.println("No conversations yet.");
            return;
        }
        for (int i = 0; i < convs.size(); i++) {
            Conversation c = convs.get(i);
            String counterpart = isVendor ? c.getFamilyName() : c.getVendorName();
            System.out.printf("%d. %s | Event: %s (%s) | Service: %s | Unread: %d%n",
                    i + 1, counterpart, c.getEventName(), c.getEventDate(), c.getServiceCategory(), c.getUnreadCount());
        }
        int idx = readInt("Open conversation number (0 to back): ") - 1;
        if (idx < 0 || idx >= convs.size()) {
            return;
        }
        Conversation conv = convs.get(idx);
        if (isVendor) {
            System.out.printf("%n--- Enquiry Details: %s | Wedding: %s (%s) | Event: %s (%s) | Guests: %d | Budget: %s ---%n",
                    conv.getFamilyName(), conv.getWeddingDate(), conv.getWeddingPlace(),
                    conv.getEventName(), conv.getEventDate(), conv.getSharedGuestCount(),
                    conv.getSharedEventBudget() == null ? "Not shared" : conv.getSharedEventBudget());
        }
        List<Message> messages = messageService.openConversation(conv.getConversationId(), user.getUserId());
        for (Message m : messages) {
            System.out.printf("[%s] %s: %s%n", m.getSentAt(), m.getSenderUsername(), m.getContent());
        }
        String reply = readLine("Reply (leave blank to go back): ");
        if (!reply.isBlank()) {
            messageService.reply(conv.getConversationId(), user.getUserId(), reply);
            System.out.println("Reply sent.");
        }
    }

    private static VendorCategory readCategory() {
        VendorCategory[] cats = VendorCategory.values();
        System.out.println("Service Categories:");
        for (int i = 0; i < cats.length; i++) {
            System.out.printf("%d. %s%n", i + 1, cats[i]);
        }
        int idx = readInt("Select category: ") - 1;
        if (idx < 0 || idx >= cats.length) {
            throw new IllegalArgumentException("Invalid category.");
        }
        return cats[idx];
    }

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return SCANNER.nextLine().trim();
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = SCANNER.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    private static BigDecimal readBigDecimal(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = SCANNER.nextLine().trim();
            try {
                return new BigDecimal(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid amount.");
            }
        }
    }

    private static Date readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = SCANNER.nextLine().trim();
            try {
                return Date.valueOf(line);
            } catch (IllegalArgumentException e) {
                System.out.println("Please enter date in YYYY-MM-DD format.");
            }
        }
    }
}
