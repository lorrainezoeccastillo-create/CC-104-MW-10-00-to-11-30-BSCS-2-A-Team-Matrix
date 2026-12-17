# Camarines Norte Provincial Library Overhauled System

> **Presented by The Matrix**  
> *A localized, offline digital library management system tailored for the Provincial Capitol's Library in Camarines Norte.*

---

## 🏛️ System Overview

This system modernizes the Camarines Norte Provincial Library from traditional physical logbooks, manual index cards, and rubber ink stamps into a fast, organized, and centralized digital system.

### Key Objectives Addressed:
1. **Speed & Organization:** Streamlines book management and eliminates manual paper logbooks.
2. **Book Record Tracking:** Centralized inventory tracking total copies, available copies, and shelf locations.
3. **Easy Search for Readers:** Fast filtering by title, author, category, ISBN, and availability.
4. **Due Date & Overdue Management:** Automated overdue monitoring, due date alerts, and tracking whether borrowed books are returned on time.

---

## ⚙️ Technical Architecture & Constraints

As strictly requested:
- **Frontend:** **Only HTML and CSS** (100% pure HTML5 and CSS3 — zero JavaScript).
- **Backend:** **Only Java** (built with Java SE standard `com.sun.net.httpserver.HttpServer` with clean MVC separation).
- **Database:** **SQLite** (bundled with `sqlite-jdbc` in `lib/`, storing persistent data locally in `data/library.db`).
- **Network Mode:** **Strictly Localized (Offline)** — binds exclusively to `http://127.0.0.1:8080/` without requiring an internet connection or external servers.

---

## 📊 Dashboard & System Features

### 1. 📚 BOOKS Management
- **Catalog Inventory:** Displays Book ID, ISBN code, Title, Author, Category, Shelf Location, Total Copies, and Available Copies.
- **Search & Filters (Linear Search $O(n)$):** Search by keyword across titles, authors, categories, ISBNs, and shelf locations; filter by category or availability.
- **Fast $O(1)$ Lookup:** Powered by Java `HashMap<Integer, Book>` for instantaneous retrieval by Book ID.
- **Add / Edit / Delete:** Full CRUD operations to register new books, update shelf placement or copy counts, and remove obsolete records.

### 2. 🔄 Borrowed & Returned (History & Recently)
- **Recently Borrowed:** Quick dashboard widget showing active loans with borrower details, due dates, and patron violation standings.
- **Recently Returned:** Widget logging recently cleared returns, distinguishing between on-time and late returns.
- **Full History Log:** Complete audit trail of all transactions with filters for active loans (`BORROWED`), settled records (`RETURNED`), or late returns (`OVERDUE`).
- **Staff Accountability:** Records which librarian/staff member processed each transaction (Princess Totanes, Karl Relevo, Lorraine Castillo, Shan Zaki Laxina, etc.).
- **One-Click Return:** Quickly processes book returns, automatically marks status as settled, and increments available shelf copies.

### 3. ⏰ Overdue Book Tracking & Due Dates Monitor
- **Automated Overdue Detection ($O(n)$ Scan):** Automatically scans active loans against current calendar date.
- **Visual Alert Banners:** Highlighting overdue items with exact day counts late.
- **Due Soon Tracker:** Identifies books due within 3 days (or due today) to notify staff in advance.
- **Overdue Fine Calculation:** Automatically tracks late days and calculates overdue fines (₱5.00/day) as authorized in library policies.

### 4. ⚠️ Violation Counter & 🚩 Red Tag Indicators
- **Violation Counter:** Automatically tallies violations for every patron (active overdue books + historical late returns).
- **Standing Badges:**
  - `0 Violations (Clean)`: Patron is in good standing.
  - `1 Violation`: Minor notice on patron profile.
  - `⚠️ 2+ Violations`: Repeat violator alert.
- **🚩 Red Tag Indicators:** Patrons holding an active overdue book or with 2+ violations are automatically **Red-Tagged**. Borrowing forms display caution warnings requiring supervisory clearance before releasing new loans.

### 5. 🔔 Automatic Librarian Notifications
- **Automated Alert Dispatches:** System automatically scans overdue records and dispatches targeted alerts to the assigned librarian.
- **Staff Filtering:** Librarians can filter notifications to view tasks assigned specifically to their name.
- **Actionable Retrieval Notice:** Provides borrower contact details and days overdue for rapid retrieval follow-up.

### 6. ⚙️ System Settings (Dark Mode / Light Mode & Circulation Rules)
- **Light Mode & Dark Mode:** Switch cleanly between Warm Cream Light Mode and low-glare Dark Mode via the Settings tab or the quick header toggle button, persisted locally in SQLite (`settings` table).
- **Circulation Policies:** Customize default borrow period (days), Due Soon alert window (days), and repeat-violator Red-Tag threshold.
- **Terminal Identity:** Configure library display name and terminal location.

---

## 📁 Project Structure

```text
camarines-norte-library-system/
├── src/
│   └── org/cnpl/library/
│       ├── Main.java              # Localized HTTP server & routing (127.0.0.1:8080)
│       ├── db/
│       │   └── DatabaseManager.java # SQLite connection, table schemas, indexes, seed data
│       ├── model/
│       │   ├── Book.java          # Book entity (copies, shelf, metadata)
│       │   ├── BorrowRecord.java  # Transaction entity (dates, violations, overdue fines)
│       │   ├── LibrarianNotification.java # Automated notification entity
│       │   └── User.java          # Staff and reader patron entity
│       ├── service/
│       │   ├── LibraryService.java # Business logic, in-memory cache sync (HashMap & ArrayList)
│       │   └── SearchAlgorithm.java # Linear Search O(n), Binary Search, Overdue Scan
│       └── ui/
│           └── HtmlRenderer.java  # Pure HTML/CSS template renderer (No JS)
├── web/
│   └── css/
│       └── style.css              # Custom styling (Red Tag badges, notification cards)
├── lib/
│   ├── sqlite-jdbc-3.45.1.0.jar   # SQLite JDBC Driver
│   ├── slf4j-api-1.7.36.jar       # Logger API
│   └── slf4j-simple-1.7.36.jar    # Simple logger binding
├── data/
│   └── library.db                 # Auto-generated SQLite database
├── build.bat                      # Windows compilation script
├── run.bat                        # Windows server launch script
├── start.bat                      # One-click build + run + open browser
└── README.md                      # Documentation
```

---

## 🚀 How to Run the System (Windows)

### Prerequisites:
- **Java JDK (version 8 or higher, e.g., JDK 11, 17, or 21)** installed on your machine.
- Verify in terminal:
  ```powershell
  javac -version
  java -version
  ```

### Quick One-Click Launch:
Simply double-click:
```bat
start.bat
```
This script will:
1. Automatically compile the Java classes into `./bin/`.
2. Start the localized server on `http://127.0.0.1:8080/`.
3. Open the Library Dashboard in your default web browser.

---

## 👥 Project Team (The Matrix)
- **Princess Cassandra P. Totanes** — *Project Manager & System Analyst*
- **Karl Lawrence F. Relevo** — *Back-end Developer*
- **Lorraine Zoe C. Castillo** — *Front-end Development (UI/UX)*
- **Aries Bianca M. Mago** — *Front-end Development (Client Logic)*
- **Kian Earl Jalimao** — *Data Administrator*
- **Shan Zaki Laxina** — *Documentation & Scope Manager*
