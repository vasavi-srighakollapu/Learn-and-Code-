package com.wedding.ui;

import com.wedding.model.Booking;
import com.wedding.model.Conversation;
import com.wedding.model.PricingType;
import com.wedding.model.Quotation;
import com.wedding.model.QuotationRequest;
import com.wedding.model.User;
import com.wedding.model.Vendor;
import com.wedding.model.VendorCategory;
import com.wedding.model.VendorProfileRequest;
import com.wedding.service.EnquiryMessageService;
import com.wedding.service.QuotationBookingService;
import com.wedding.service.VendorService;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.List;
import java.util.Optional;

public class VendorController {
    private final ConsoleIO io;
    private final VendorService vendorService;
    private final EnquiryMessageService messageService;
    private final QuotationBookingService quotationService;
    private final ConversationView conversationView;

    public VendorController(ConsoleIO io, VendorService vendorService, EnquiryMessageService messageService,
                            QuotationBookingService quotationService, ConversationView conversationView) {
        this.io = io;
        this.vendorService = vendorService;
        this.messageService = messageService;
        this.quotationService = quotationService;
        this.conversationView = conversationView;
    }

    public void runSession(User user) {
        while (true) {
            Optional<Vendor> vendorOpt = vendorService.getByUserId(user.getUserId());
            if (vendorOpt.isEmpty()) {
                if (!promptInitialProfileSetup(user.getUserId())) {
                    return;
                }
                continue;
            }
            if (!handleDashboardMenu(user, vendorOpt.get())) {
                return;
            }
        }
    }

    private boolean promptInitialProfileSetup(int userId) {
        System.out.println("\n--- Vendor Profile Setup Required ---");
        System.out.println("1. Create Vendor Profile\n2. Logout");
        int choice = io.readInt("Choose option: ");
        if (choice == 1) {
            saveProfile(userId);
            return true;
        }
        return choice != 2;
    }

    private boolean handleDashboardMenu(User user, Vendor vendor) {
        int unread = messageService.getUnreadCountForVendor(vendor.getVendorId(), user.getUserId());
        int quoteCount = quotationService.getQuotationsForVendor(vendor.getVendorId()).size();
        int bookingCount = quotationService.getBookingsForVendor(vendor.getVendorId()).size();

        printDashboardMenu(vendor, unread, quoteCount, bookingCount);
        int choice = io.readInt("Choose option: ");
        try {
            switch (choice) {
                case 1 -> manageProfile(user.getUserId(), vendor);
                case 2 -> openMessageBox(user, vendor);
                case 3 -> sendQuotation(user, vendor);
                case 4 -> showQuotations(vendor);
                case 5 -> showBookings(vendor);
                case 6 -> { return false; }
                default -> System.out.println("Invalid option.");
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
        return true;
    }

    private void printDashboardMenu(Vendor vendor, int unread, int quoteCount, int bookingCount) {
        System.out.println("\n=== Vendor Dashboard: " + vendor.getBusinessName() + " (" + vendor.getCategory() + ") ===");
        System.out.println("Alerts: " + unread + " unread enquiry/message(s) | "
                + quoteCount + " quotation(s) sent | " + bookingCount + " booking(s)");
        System.out.println("1. View / Update Business Profile");
        System.out.println("2. Enquiries & Message Box (" + unread + " unread)");
        System.out.println("3. Send Final Quotation");
        System.out.println("4. View Quotations Sent");
        System.out.println("5. My Bookings");
        System.out.println("6. Logout");
    }

    private void manageProfile(int userId, Vendor vendor) {
        String businessName = vendor.getBusinessName();
        VendorCategory category = vendor.getCategory();
        String servicesOffered = vendor.getServicesOffered();
        BigDecimal minPrice = vendor.getMinPrice();
        BigDecimal maxPrice = vendor.getMaxPrice();
        String cityArea = vendor.getCityArea();
        String phone = vendor.getPhone();
        String email = vendor.getEmail();

        while (true) {
            System.out.println("\n--- My Vendor Profile ---");
            System.out.println("1. Business Name   : " + businessName);
            System.out.println("2. Category        : " + category);
            System.out.println("3. Services Offered: " + servicesOffered);
            System.out.println("4. Minimum Price   : " + minPrice);
            System.out.println("5. Maximum Price   : " + maxPrice);
            System.out.println("6. City / Area     : " + cityArea);
            System.out.println("7. Phone           : " + phone);
            System.out.println("8. Email           : " + email);
            System.out.println("9. Save & Back");
            System.out.println("0. Back without saving");

            int choice = io.readInt("Choose option to modify (1-8), 9 to save, or 0 to cancel: ");
            switch (choice) {
                case 1 -> businessName = io.readLine("New Business Name: ");
                case 2 -> category = io.readCategory();
                case 3 -> servicesOffered = io.readLine("New Services Offered: ");
                case 4 -> minPrice = io.readBigDecimal("New Minimum Price: ");
                case 5 -> maxPrice = io.readBigDecimal("New Maximum Price: ");
                case 6 -> cityArea = io.readLine("New City / Area: ");
                case 7 -> phone = io.readPhone("New Phone: ");
                case 8 -> email = io.readLine("New Email: ");
                case 9 -> {
                    vendorService.saveProfile(new VendorProfileRequest(
                            userId, businessName, category, servicesOffered,
                            minPrice, maxPrice, cityArea, phone, email));
                    System.out.println("Vendor profile saved!");
                    return;
                }
                case 0 -> { return; }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    private void saveProfile(int userId) {
        VendorProfileRequest request = new VendorProfileRequest(
                userId,
                io.readLine("Business Name: "),
                io.readCategory(),
                io.readLine("Services Offered: "),
                io.readBigDecimal("Minimum Price: "),
                io.readBigDecimal("Maximum Price: "),
                io.readLine("City / Area: "),
                io.readPhone("Phone: "),
                io.readLine("Email: ")
        );
        vendorService.saveProfile(request);
        System.out.println("Vendor profile saved!");
    }

    private void openMessageBox(User user, Vendor vendor) {
        List<Conversation> conversations = messageService.getVendorConversations(vendor.getVendorId(), user.getUserId());
        conversationView.openVendorInbox(user, conversations);
    }

    private void sendQuotation(User user, Vendor vendor) {
        List<Conversation> conversations = messageService.getVendorConversations(vendor.getVendorId(), user.getUserId());
        if (conversations.isEmpty()) {
            System.out.println("No enquiries available to quote.");
            return;
        }
        printEnquiryList(conversations);
        int index = io.readInt("Select enquiry number (0 to cancel): ") - 1;
        if (index < 0 || index >= conversations.size()) {
            return;
        }
        Conversation conversation = conversations.get(index);
        PricingType pricingType = selectPricingType(conversation.getSharedGuestCount());
        BigDecimal amount = io.readBigDecimal(pricingType == PricingType.PER_PLATE ? "Per-plate rate: " : "Fixed amount: ");
        String inclusions = io.readLine("Inclusions: ");
        Date validUntil = io.readDate("Valid Until (YYYY-MM-DD): ");

        Quotation quotation = quotationService.sendFinalQuotation(new QuotationRequest(
                vendor.getVendorId(), conversation.getConversationId(), pricingType, amount, inclusions, validUntil));
        System.out.println("Final quotation sent! Total calculated amount: " + quotation.getTotalAmount());
    }

    private void printEnquiryList(List<Conversation> conversations) {
        for (int i = 0; i < conversations.size(); i++) {
            Conversation conv = conversations.get(i);
            String sharedBudget = conv.getSharedEventBudget() == null
                    ? "Not shared"
                    : conv.getSharedEventBudget().toString();
            System.out.printf("%d. Family: %s | Event: %s (%s) | Guests: %d | Shared Budget: %s%n",
                    i + 1, conv.getFamilyName(), conv.getEventName(), conv.getEventDate(),
                    conv.getSharedGuestCount(), sharedBudget);
        }
    }

    private PricingType selectPricingType(int guestCount) {
        System.out.println("Pricing Type:\n1. FIXED\n2. PER_PLATE (multiplied by " + guestCount + " guests)");
        return io.readInt("Choose: ") == 2 ? PricingType.PER_PLATE : PricingType.FIXED;
    }

    private void showQuotations(Vendor vendor) {
        List<Quotation> quotations = quotationService.getQuotationsForVendor(vendor.getVendorId());
        if (quotations.isEmpty()) {
            System.out.println("No quotations sent yet.");
            return;
        }
        for (Quotation quotation : quotations) {
            System.out.printf("[%s] Family: %s | Event: %s | Type: %s | Total: %s | Valid: %s%n",
                    quotation.getStatus(), quotation.getFamilyName(), quotation.getEventName(),
                    quotation.getPricingType(), quotation.getTotalAmount(), quotation.getValidUntil());
        }
    }

    private void showBookings(Vendor vendor) {
        List<Booking> bookings = quotationService.getBookingsForVendor(vendor.getVendorId());
        if (bookings.isEmpty()) {
            System.out.println("No confirmed bookings yet.");
            return;
        }
        System.out.println("\n--- My Bookings ---");
        for (Booking booking : bookings) {
            System.out.printf("Booking #%d | Family: %s | Event: %s (%s) | Amount: %s%n",
                    booking.getBookingId(), booking.getFamilyName(), booking.getEventName(),
                    booking.getEventDate(), booking.getAmount());
        }
    }
}
