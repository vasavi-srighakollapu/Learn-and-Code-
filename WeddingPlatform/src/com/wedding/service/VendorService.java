package com.wedding.service;

import com.wedding.dao.VendorDAO;
import com.wedding.model.Vendor;
import com.wedding.model.VendorCategory;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class VendorService {
    private final VendorDAO vendorDAO = new VendorDAO();

    public Vendor getByUserId(int userId) throws SQLException {
        return vendorDAO.findByUserId(userId);
    }

    public Vendor getById(int vendorId) throws SQLException {
        return vendorDAO.findById(vendorId);
    }

    public List<Vendor> discoverByCategory(VendorCategory category) throws SQLException {
        return vendorDAO.findByCategory(category);
    }

    public Vendor saveProfile(int userId, String businessName, VendorCategory category,
                              String servicesOffered, BigDecimal minPrice, BigDecimal maxPrice,
                              String cityArea, String phone, String email) throws SQLException {
        if (businessName == null || businessName.isBlank()) {
            throw new IllegalArgumentException("Business name is required.");
        }
        if (minPrice == null || maxPrice == null || minPrice.compareTo(BigDecimal.ZERO) < 0 || maxPrice.compareTo(minPrice) < 0) {
            throw new IllegalArgumentException("Invalid price range (max price must be >= min price >= 0).");
        }

        Vendor existing = vendorDAO.findByUserId(userId);
        if (existing == null) {
            Vendor v = new Vendor();
            v.setUserId(userId);
            v.setBusinessName(businessName.trim());
            v.setCategory(category);
            v.setServicesOffered(servicesOffered.trim());
            v.setMinPrice(minPrice);
            v.setMaxPrice(maxPrice);
            v.setCityArea(cityArea.trim());
            v.setPhone(phone.trim());
            v.setEmail(email.trim());
            vendorDAO.createVendor(v);
            return v;
        } else {
            existing.setBusinessName(businessName.trim());
            existing.setCategory(category);
            existing.setServicesOffered(servicesOffered.trim());
            existing.setMinPrice(minPrice);
            existing.setMaxPrice(maxPrice);
            existing.setCityArea(cityArea.trim());
            existing.setPhone(phone.trim());
            existing.setEmail(email.trim());
            vendorDAO.updateVendor(existing);
            return existing;
        }
    }
}
