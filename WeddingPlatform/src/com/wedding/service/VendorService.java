package com.wedding.service;

import com.wedding.dao.VendorDAO;
import com.wedding.model.Vendor;
import com.wedding.model.VendorCategory;
import com.wedding.model.VendorProfileRequest;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.List;
import java.util.Optional;

public class VendorService {
    private final VendorDAO vendorDAO = new VendorDAO();

    public Optional<Vendor> getByUserId(int userId) {
        return vendorDAO.findByUserId(userId);
    }

    public Optional<Vendor> getById(int vendorId) {
        return vendorDAO.findById(vendorId);
    }

    public List<Vendor> discoverByCategory(VendorCategory category) {
        return vendorDAO.findByCategory(category);
    }

    public List<Vendor> discoverAvailableByCategory(VendorCategory category, Date eventDate) {
        return vendorDAO.findAvailableByCategoryAndDate(category, eventDate);
    }

    public Vendor saveProfile(VendorProfileRequest request) {
        validateProfile(request);
        Optional<Vendor> existing = vendorDAO.findByUserId(request.userId());
        return existing.isPresent()
                ? updateExistingVendor(existing.get(), request)
                : createNewVendor(request);
    }

    private Vendor createNewVendor(VendorProfileRequest request) {
        Vendor vendor = new Vendor();
        vendor.setUserId(request.userId());
        populateVendorFields(vendor, request);
        vendorDAO.createVendor(vendor);
        return vendor;
    }

    private Vendor updateExistingVendor(Vendor existing, VendorProfileRequest request) {
        populateVendorFields(existing, request);
        vendorDAO.updateVendor(existing);
        return existing;
    }

    private void populateVendorFields(Vendor vendor, VendorProfileRequest request) {
        vendor.setBusinessName(request.businessName().trim());
        vendor.setCategory(request.category());
        vendor.setServicesOffered(request.servicesOffered().trim());
        vendor.setMinPrice(request.minPrice());
        vendor.setMaxPrice(request.maxPrice());
        vendor.setCityArea(request.cityArea().trim());
        vendor.setPhone(request.phone().trim());
        vendor.setEmail(request.email().trim());
    }

    private void validateProfile(VendorProfileRequest request) {
        if (request.businessName() == null || request.businessName().isBlank()) {
            throw new IllegalArgumentException("Business name is required.");
        }
        if (request.phone() == null || !request.phone().trim().matches("\\d{10}")) {
            throw new IllegalArgumentException("Phone number must be exactly 10 digits.");
        }
        if (request.minPrice() == null
                || request.maxPrice() == null
                || request.minPrice().compareTo(BigDecimal.ZERO) < 0
                || request.maxPrice().compareTo(request.minPrice()) < 0) {
            throw new IllegalArgumentException("Invalid price range (max price must be >= min price >= 0).");
        }
    }
}
