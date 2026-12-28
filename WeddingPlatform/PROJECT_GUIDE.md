# WeddingPlatform — Project Explanation & Code Map

This document explains how **WeddingPlatform** works, how its folders are organized, and **where specific features and technical concepts are implemented**.

---

## 1. What This Project Is
**WeddingPlatform** is a **console-based Java + MySQL application** that connects **Wedding Families** and **Vendors**:
- **Wedding Families** can register, set up wedding details and per-event dates (`Haldi`, `Sangeet`, `Wedding`, `Reception`, plus custom events), allocate/move budgets across events, search vendors by category, send enquiries, chat in an in-app message box, review quotations, and confirm bookings.
- **Vendors** can register, create/update their business profile (category, price range, city/area, contact info), view incoming enquiries, reply to families, send a final quotation (`FIXED` or `PER_PLATE`), and view confirmed bookings.

---

## 2. Tech Stack & Libraries
| Component | What is used | Where |
|---|---|---|
| Language | Core Java (records, `Optional`, `switch` expressions, `BigDecimal`, `java.sql.Date`) | `src/com/wedding/...` |
| Database | MySQL (`wedding_platform` schema, 9 tables) | `sql/schema.sql` |
| DB Driver | MySQL Connector/J (`mysql-connector-j-26.10.0.jar`) | `lib/mysql-connector-j-26.10.0.jar` |
| DB Access | Raw JDBC (`Connection`, `PreparedStatement`, `ResultSet`) | `src/com/wedding/dao/*.java` |
| Security | `SecureRandom` salt + `SHA-256` password hashing | `src/com/wedding/util/PasswordUtil.java` |

---

## 3. Architecture (Layered Design)

The project follows a clean 4-layer architecture inside `src/com/wedding/`:

```text
Main.java (wires everything together)
   │
   ▼
ui/          ──► Console menus & user input/output (Controllers & Views)
   │
   ▼
service/     ──► Business rules, validations, budget & workflow logic
   │
   ▼
dao/         ──► SQL queries & JDBC mapping to MySQL
   │
   ▼
model/       ──► Data classes (entities), enums, and request records
```

Supporting packages:
- `util/` — Database connections/transactions (`DBConnection.java`) and password hashing (`PasswordUtil.java`).
- `exception/` — Custom runtime exceptions (`DataAccessException.java`, `OverBudgetException.java`).

---

## 4. "Where Did We Use Specific Things?" (Quick Reference)

### Authentication & Security
- **Login & Registration flow:** `ui/AuthController.java` → `service/AuthService.java` → `dao/UserDAO.java`
- **Password salting & SHA-256 hashing:** `util/PasswordUtil.java` (`generateSalt`, `hashPassword`, `verifyPassword` using constant-time `MessageDigest.isEqual`)
- **Roles (`WEDDING_FAMILY`, `VENDOR`):** `model/Role.java`, stored in `users.role` (`sql/schema.sql`), routed in `AuthController.handleLogin()`

### Database & Transactions
- **JDBC Connection & Credentials:** `util/DBConnection.java` (`getConnection()`)
- **Manual SQL Transactions (commit / rollback):** `util/DBConnection.java` (`executeInTransaction(SqlTransaction)`)
  - Used when moving budget between events: `dao/EventDAO.java` (`moveBudget`)
  - Used when confirming a booking (updating quotation status, adding committed amount, updating service status, inserting booking): `service/QuotationBookingService.java` (`confirmQuotationBooking`)

### Wedding Setup, Events & Per-Event Dates
- **Default Events (`Haldi`, `Sangeet`, `Wedding`, `Reception`):** `service/WeddingService.java` (`DEFAULT_EVENTS`)
- **Asking for a separate date for each event:**
  - `ui/FamilyController.java` (`setupOrUpdateWedding`, `readEventDates`) prompts for each event's date during both initial setup and wedding updates.
  - `ui/FamilyController.java` (`addCustomEvent`) prompts for custom event dates.
  - `service/WeddingService.java` (`createNewWeddingWithDefaultEvents`, `updateExistingWedding`) saves/updates each event's date.
  - `dao/EventDAO.java` (`createEvent`, `updateEventDate`) writes `events.event_date` in MySQL.

### Budget Management
- **Budget rules (cannot exceed total wedding budget, cannot go below committed amount):** `service/WeddingService.java` (`setEventBudget`, `moveBudget`, `updateExistingWedding`)
- **Over-budget booking warning & override:**
  - `exception/OverBudgetException.java`
  - `service/QuotationBookingService.java` (`acceptQuotation` throws `OverBudgetException`; `acceptQuotationOverBudget` allows explicit confirmation)
  - `ui/FamilyController.java` catches `OverBudgetException` when reviewing quotations and asks if the family wants to proceed anyway.

### Vendor Discovery, Enquiries & Messaging
- **Vendor Categories (`HALL`, `FOOD`, `DECORATION`, `PHOTOGRAPHY`, `MUSIC_DJ`, `HOTEL`):** `model/VendorCategory.java`
- **Event Service Tracking (`NOT_CONTACTED`, `ENQUIRY_SENT`, `QUOTE_RECEIVED`, `BOOKED`, `REJECTED`):** `model/ServiceStatus.java`, `event_services` table, updated via `dao/EventDAO.java` (`updateServiceStatus`)
- **Sending Enquiries & Sharing Budget/Guest Count:** `model/EnquiryRequest.java` → `service/EnquiryMessageService.java` (`sendEnquiry`) → `dao/MessageDAO.java` (`createOrGetConversation`, `sendMessage`)
- **Shared Conversation / Message Box UI:** `ui/ConversationView.java` (used by both `FamilyController` and `VendorController`)

### Quotations & Bookings
- **Pricing Types (`FIXED`, `PER_PLATE`):** `model/PricingType.java`; `PER_PLATE` multiplies rate by `shared_guest_count` in `service/QuotationBookingService.java` (`buildQuotation`)
- **Quotation Lifecycle (`PENDING`, `ACCEPTED`, `REJECTED`):** `model/QuotationStatus.java`, `service/QuotationBookingService.java`, `dao/QuotationDAO.java`
- **Confirmed Bookings:** `model/Booking.java`, `dao/BookingDAO.java`, `bookings` table

---

## 5. Database Tables (`sql/schema.sql`)
1. **`users`** — Login credentials (`username`, `password_hash`, `salt`, `role`).
2. **`weddings`** — One wedding profile per family user (`family_name`, `wedding_date`, `place`, `location`, `guest_count`, `total_budget`).
3. **`events`** — Events belonging to a wedding (`event_name`, `event_date`, `allocated_budget`, `committed_amount`).
4. **`vendors`** — One business profile per vendor user (`business_name`, `category`, `services_offered`, `min_price`, `max_price`, `city_area`, `phone`, `email`).
5. **`event_services`** — Tracks status of each `VendorCategory` for each `Event`.
6. **`conversations`** — One thread per `(wedding_id, vendor_id, event_id)`.
7. **`messages`** — Individual messages inside a conversation, with `is_read` tracking.
8. **`quotations`** — One final quotation per conversation (`pricing_type`, `rate_or_amount`, `total_amount`, `inclusions`, `valid_until`, `status`).
9. **`bookings`** — Created when a family accepts a quotation (`quotation_id`, `event_id`, `vendor_id`, `wedding_id`, `amount`).

---

## 6. How to Compile & Run
From the `WeddingPlatform` directory (PowerShell):
```powershell
# Compile all sources into out/
$files = Get-ChildItem -Path "src" -Filter *.java -Recurse | ForEach-Object { $_.FullName }
javac -d "out" -cp "lib/mysql-connector-j-26.10.0.jar" $files

# Run the application (requires MySQL running with sql/schema.sql loaded)
java -cp "out;lib/mysql-connector-j-26.10.0.jar" com.wedding.Main
```
