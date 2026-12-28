package com.wedding;

import com.wedding.service.AuthService;
import com.wedding.service.EnquiryMessageService;
import com.wedding.service.QuotationBookingService;
import com.wedding.service.VendorService;
import com.wedding.service.WeddingService;
import com.wedding.ui.AuthController;
import com.wedding.ui.ConsoleIO;
import com.wedding.ui.ConversationView;
import com.wedding.ui.FamilyController;
import com.wedding.ui.VendorController;

public class Main {
    public static void main(String[] args) {
        ConsoleIO io = new ConsoleIO();
        AuthService authService = new AuthService();
        WeddingService weddingService = new WeddingService();
        VendorService vendorService = new VendorService();
        EnquiryMessageService messageService = new EnquiryMessageService();
        QuotationBookingService quotationService = new QuotationBookingService();
        ConversationView conversationView = new ConversationView(io, messageService);

        FamilyController familyController = new FamilyController(
                io, weddingService, vendorService, messageService, quotationService, conversationView);
        VendorController vendorController = new VendorController(
                io, vendorService, messageService, quotationService, conversationView);
        AuthController authController = new AuthController(
                io, authService, familyController, vendorController);

        authController.run();
    }
}
