-- Wedding Planning Platform for Families & Vendors
-- Core Phase 1 MySQL Schema

CREATE DATABASE IF NOT EXISTS wedding_platform;
USE wedding_platform;

-- 1. Users (Authentication & Role-Based Access)
CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(256) NOT NULL,
    salt VARCHAR(64) NOT NULL,
    role ENUM('WEDDING_FAMILY', 'VENDOR') NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Wedding Families / Wedding Details
CREATE TABLE IF NOT EXISTS weddings (
    wedding_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    family_name VARCHAR(150) NOT NULL,
    wedding_date DATE NOT NULL,
    place VARCHAR(150) NOT NULL,
    location VARCHAR(200) NOT NULL,
    guest_count INT NOT NULL CHECK (guest_count > 0),
    total_budget DECIMAL(12, 2) NOT NULL CHECK (total_budget > 0),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 3. Events (Haldi, Sangeet, Wedding, Reception, or custom)
CREATE TABLE IF NOT EXISTS events (
    event_id INT AUTO_INCREMENT PRIMARY KEY,
    wedding_id INT NOT NULL,
    event_name VARCHAR(100) NOT NULL,
    event_date DATE NOT NULL,
    guest_count INT NOT NULL DEFAULT 1 CHECK (guest_count > 0),
    allocated_budget DECIMAL(12, 2) NOT NULL DEFAULT 0.00 CHECK (allocated_budget >= 0),
    committed_amount DECIMAL(12, 2) NOT NULL DEFAULT 0.00 CHECK (committed_amount >= 0),
    FOREIGN KEY (wedding_id) REFERENCES weddings(wedding_id) ON DELETE CASCADE,
    UNIQUE KEY uk_wedding_event (wedding_id, event_name)
);

-- 4. Vendor Profiles
CREATE TABLE IF NOT EXISTS vendors (
    vendor_id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL UNIQUE,
    business_name VARCHAR(150) NOT NULL,
    category ENUM('HALL', 'FOOD', 'DECORATION', 'PHOTOGRAPHY', 'MUSIC_DJ', 'HOTEL') NOT NULL,
    services_offered TEXT NOT NULL,
    min_price DECIMAL(12, 2) NOT NULL CHECK (min_price >= 0),
    max_price DECIMAL(12, 2) NOT NULL,
    city_area VARCHAR(150) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    email VARCHAR(150) NOT NULL,
    CONSTRAINT chk_vendor_price_range CHECK (max_price >= min_price),
    FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 5. Event Service Status Tracking (per event & category)
CREATE TABLE IF NOT EXISTS event_services (
    event_service_id INT AUTO_INCREMENT PRIMARY KEY,
    event_id INT NOT NULL,
    category ENUM('HALL', 'FOOD', 'DECORATION', 'PHOTOGRAPHY', 'MUSIC_DJ', 'HOTEL') NOT NULL,
    status ENUM('NOT_CONTACTED', 'ENQUIRY_SENT', 'QUOTE_RECEIVED', 'BOOKED', 'REJECTED') NOT NULL DEFAULT 'NOT_CONTACTED',
    FOREIGN KEY (event_id) REFERENCES events(event_id) ON DELETE CASCADE,
    UNIQUE KEY uk_event_category (event_id, category)
);

-- 6. Conversations (One per family/wedding, vendor, and event)
CREATE TABLE IF NOT EXISTS conversations (
    conversation_id INT AUTO_INCREMENT PRIMARY KEY,
    wedding_id INT NOT NULL,
    vendor_id INT NOT NULL,
    event_id INT NOT NULL,
    service_category ENUM('HALL', 'FOOD', 'DECORATION', 'PHOTOGRAPHY', 'MUSIC_DJ', 'HOTEL') NOT NULL,
    shared_guest_count INT NOT NULL,
    shared_event_budget DECIMAL(12, 2) NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (wedding_id) REFERENCES weddings(wedding_id) ON DELETE CASCADE,
    FOREIGN KEY (vendor_id) REFERENCES vendors(vendor_id) ON DELETE CASCADE,
    FOREIGN KEY (event_id) REFERENCES events(event_id) ON DELETE CASCADE,
    UNIQUE KEY uk_family_vendor_event (wedding_id, vendor_id, event_id)
);

-- 7. Messages (In-App Message Box)
CREATE TABLE IF NOT EXISTS messages (
    message_id INT AUTO_INCREMENT PRIMARY KEY,
    conversation_id INT NOT NULL,
    sender_user_id INT NOT NULL,
    content TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (conversation_id) REFERENCES conversations(conversation_id) ON DELETE CASCADE,
    FOREIGN KEY (sender_user_id) REFERENCES users(user_id) ON DELETE CASCADE
);

-- 8. Quotations (One final quotation per conversation/enquiry)
CREATE TABLE IF NOT EXISTS quotations (
    quotation_id INT AUTO_INCREMENT PRIMARY KEY,
    conversation_id INT NOT NULL UNIQUE,
    vendor_id INT NOT NULL,
    pricing_type ENUM('FIXED', 'PER_PLATE') NOT NULL,
    rate_or_amount DECIMAL(12, 2) NOT NULL CHECK (rate_or_amount > 0),
    total_amount DECIMAL(12, 2) NOT NULL CHECK (total_amount > 0),
    inclusions TEXT NOT NULL,
    valid_until DATE NOT NULL,
    status ENUM('PENDING', 'ACCEPTED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (conversation_id) REFERENCES conversations(conversation_id) ON DELETE CASCADE,
    FOREIGN KEY (vendor_id) REFERENCES vendors(vendor_id) ON DELETE CASCADE
);

-- 9. Bookings (Created when a quotation is accepted)
CREATE TABLE IF NOT EXISTS bookings (
    booking_id INT AUTO_INCREMENT PRIMARY KEY,
    quotation_id INT NOT NULL UNIQUE,
    event_id INT NOT NULL,
    vendor_id INT NOT NULL,
    wedding_id INT NOT NULL,
    amount DECIMAL(12, 2) NOT NULL CHECK (amount > 0),
    booked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (quotation_id) REFERENCES quotations(quotation_id) ON DELETE CASCADE,
    FOREIGN KEY (event_id) REFERENCES events(event_id) ON DELETE CASCADE,
    FOREIGN KEY (vendor_id) REFERENCES vendors(vendor_id) ON DELETE CASCADE,
    FOREIGN KEY (wedding_id) REFERENCES weddings(wedding_id) ON DELETE CASCADE
);
