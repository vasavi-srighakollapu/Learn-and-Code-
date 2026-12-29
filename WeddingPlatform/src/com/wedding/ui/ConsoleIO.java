package com.wedding.ui;

import com.wedding.model.VendorCategory;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.Scanner;

public class ConsoleIO {
    private final Scanner scanner = new Scanner(System.in);

    public String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public String readNonBlankLine(String prompt, String errorMessage) {
        while (true) {
            String line = readLine(prompt);
            if (!line.isBlank()) {
                return line;
            }
            System.out.println(errorMessage);
        }
    }

    public boolean readYesNo(String prompt) {
        return readLine(prompt).equalsIgnoreCase("y");
    }

    public int readInt(String prompt) {
        while (true) {
            String line = readLine(prompt);
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    public int readPositiveInt(String prompt) {
        while (true) {
            int value = readInt(prompt);
            if (value > 0) {
                return value;
            }
            System.out.println("Please enter a number greater than zero.");
        }
    }

    public BigDecimal readBigDecimal(String prompt) {
        while (true) {
            String line = readLine(prompt);
            try {
                return new BigDecimal(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid amount.");
            }
        }
    }

    public Date readDate(String prompt) {
        while (true) {
            String line = readLine(prompt);
            try {
                return Date.valueOf(line);
            } catch (IllegalArgumentException e) {
                System.out.println("Please enter date in YYYY-MM-DD format.");
            }
        }
    }

    public String readPhone(String prompt) {
        while (true) {
            String line = readLine(prompt);
            if (line.matches("\\d{10}")) {
                return line;
            }
            System.out.println("Please enter a valid 10-digit phone number.");
        }
    }

    public VendorCategory readCategory() {
        VendorCategory[] categories = VendorCategory.values();
        System.out.println("Service Categories:");
        for (int i = 0; i < categories.length; i++) {
            System.out.printf("%d. %s%n", i + 1, categories[i]);
        }
        int index = readInt("Select category: ") - 1;
        if (index < 0 || index >= categories.length) {
            throw new IllegalArgumentException("Invalid category.");
        }
        return categories[index];
    }
}
