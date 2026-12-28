package com.wedding.ui;

import com.wedding.model.Role;
import com.wedding.model.User;
import com.wedding.service.AuthService;

import java.util.Optional;

public class AuthController {
    private final ConsoleIO io;
    private final AuthService authService;
    private final FamilyController familyController;
    private final VendorController vendorController;

    public AuthController(ConsoleIO io, AuthService authService,
                          FamilyController familyController, VendorController vendorController) {
        this.io = io;
        this.authService = authService;
        this.familyController = familyController;
        this.vendorController = vendorController;
    }

    public void run() {
        System.out.println("====================================================");
        System.out.println("  Wedding Planning Platform for Families & Vendors  ");
        System.out.println("====================================================");

        while (true) {
            System.out.println("\n1. Login\n2. Register\n3. Exit");
            int choice = io.readInt("Choose option: ");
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

    private void handleLogin() {
        String username = io.readLine("Username: ");
        String password = io.readLine("Password: ");
        Optional<User> loggedIn = authService.login(username, password);
        if (loggedIn.isEmpty()) {
            System.out.println("Invalid username or password.");
            return;
        }
        User user = loggedIn.get();
        System.out.println("Welcome, " + user.getUsername() + " (" + user.getRole() + ")");
        if (user.getRole() == Role.WEDDING_FAMILY) {
            familyController.runSession(user);
        } else {
            vendorController.runSession(user);
        }
    }

    private void handleRegister() {
        String username = io.readNonBlankLine("Choose username: ", "Username cannot be empty.");
        String password = readValidPassword("Choose password (min 4 chars): ");
        Role role = selectRole();
        authService.register(username, password, role);
        System.out.println("Registration successful! Please login.");
    }

    private String readValidPassword(String prompt) {
        while (true) {
            String password = io.readLine(prompt);
            if (password.length() >= 4) {
                return password;
            }
            System.out.println("Password must be at least 4 characters.");
        }
    }

    private Role selectRole() {
        System.out.println("Select Role:\n1. Wedding Family\n2. Vendor");
        int roleChoice = io.readInt("Role: ");
        return switch (roleChoice) {
            case 1 -> Role.WEDDING_FAMILY;
            case 2 -> Role.VENDOR;
            default -> throw new IllegalArgumentException("Invalid role selection.");
        };
    }
}
