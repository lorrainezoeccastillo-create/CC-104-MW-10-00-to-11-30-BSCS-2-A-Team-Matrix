package org.cnpl.library.ui;

import org.cnpl.library.model.Book;
import org.cnpl.library.model.BorrowRecord;
import org.cnpl.library.model.LibrarianNotification;
import org.cnpl.library.service.LibraryService;

import java.time.LocalDate;
import java.util.List;

/**
 * Pure HTML & CSS Server-side Template Renderer.
 * Strictly generates valid HTML5 without client-side JavaScript.
 * Features:
 * - Overdue Book Tracking (days late, overdue severity, return deadline monitoring)
 * - Violation Counter (active + historical overdue counts)
 * - Red Tag Indicators (flagging restricted/high-risk patrons)
 * - Automatic Librarian Notifications (actionable retrieval reminders)
 * - (No monetary fine payments or fee transactions)
 */
public class HtmlRenderer {

    private static String escape(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#x27;");
    }

    private static String getHeader(LibraryService service, String activeNav, String currentPath, String message, String messageType) {
        boolean isDark = service != null && service.isDarkMode();
        String themeClass = isDark ? "theme-dark" : "theme-light";
        String libraryName = service != null ? service.getLibraryName() : "Camarines Norte Provincial Library";

        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html>\n");
        sb.append("<html lang=\"en\">\n<head>\n");
        sb.append("  <meta charset=\"UTF-8\">\n");
        sb.append("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        sb.append("  <title>").append(escape(libraryName)).append(" System</title>\n");
        sb.append("  <link rel=\"stylesheet\" href=\"/css/style.css\">\n");
        sb.append("</head>\n<body class=\"").append(themeClass).append("\">\n");

        // Header
        sb.append("<header class=\"app-header\">\n");
        sb.append("  <div class=\"header-inner\">\n");
        sb.append("    <div class=\"brand-wrapper\">\n");
        sb.append("      <div class=\"seal-icon\">CN</div>\n");
        sb.append("      <div class=\"brand-text\">\n");
        sb.append("        <h1>").append(escape(libraryName)).append("</h1>\n");
        sb.append("        <p>Overhauled Library Management System &bull; Localized Offline Terminal</p>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");
        sb.append("    <div class=\"system-badge\">\n");
        sb.append("      <span class=\"dot\"></span> Local Database: SQLite Active\n");
        sb.append("    </div>\n");
        sb.append("  </div>\n");
        sb.append("</header>\n");

        // Navigation
        sb.append("<nav class=\"app-nav\">\n");
        sb.append("  <div class=\"nav-inner\">\n");
        sb.append("    <a href=\"/dashboard\" class=\"nav-link ").append("dashboard".equals(activeNav) ? "active" : "").append("\">&#128202; Dashboard</a>\n");
        sb.append("    <a href=\"/books\" class=\"nav-link ").append("books".equals(activeNav) ? "active" : "").append("\">&#128218; Books Catalog</a>\n");
        sb.append("    <a href=\"/records\" class=\"nav-link ").append("records".equals(activeNav) ? "active" : "").append("\">&#128257; Borrowed &amp; Returned</a>\n");
        sb.append("    <a href=\"/duedates\" class=\"nav-link ").append("duedates".equals(activeNav) ? "active" : "").append("\">&#9200; Due Dates Monitor</a>\n");
        sb.append("    <a href=\"/books/add\" class=\"nav-link ").append("addbook".equals(activeNav) ? "active" : "").append("\">&#10133; Add New Book</a>\n");
        sb.append("    <a href=\"/settings\" class=\"nav-link ").append("settings".equals(activeNav) ? "active" : "").append("\">&#9881;&#65039; Settings</a>\n");
        sb.append("  </div>\n");
        sb.append("</nav>\n");

        sb.append("<main class=\"app-main\">\n");

        // Flash message banner
        if (message != null && !message.isEmpty()) {
            String cssClass = "alert-success";
            if ("error".equalsIgnoreCase(messageType)) cssClass = "alert-danger";
            else if ("warning".equalsIgnoreCase(messageType)) cssClass = "alert-warning";

            sb.append("  <div class=\"alert-banner ").append(cssClass).append("\">\n");
            sb.append("    <span>").append(escape(message)).append("</span>\n");
            sb.append("  </div>\n");
        }

        return sb.toString();
    }

    private static String getFooter(LibraryService service) {
        String libraryName = service != null ? service.getLibraryName() : "Camarines Norte Provincial Library";
        String location = service != null ? service.getTerminalLocation() : "Provincial Capitol Compound, Daet";
        return "</main>\n" +
                "<footer class=\"app-footer\">\n" +
                "  <div class=\"footer-inner\">\n" +
                "    <div>&copy; 2026 " + escape(libraryName) + " &bull; " + escape(location) + "</div>\n" +
                "    <div class=\"team-list\">Presented by The Matrix &bull; Offline Localized Edition</div>\n" +
                "  </div>\n" +
                "</footer>\n" +
                "</body>\n</html>";
    }

    private static String renderViolationBadge(int count) {
        if (count == 0) {
            return "<span class=\"badge-violation badge-violation-clean\">0 Violations (Clean)</span>";
        } else if (count == 1) {
            return "<span class=\"badge-violation badge-violation-warn\">1 Violation</span>";
        } else {
            return "<span class=\"badge-violation badge-violation-danger\">&#9888; " + count + " Violations</span>";
        }
    }

    // --- DASHBOARD VIEW ---
    public static String renderDashboard(LibraryService service, String staffFilter, String message, String messageType) {
        StringBuilder sb = new StringBuilder();
        sb.append(getHeader(service, "dashboard", "/dashboard", message, messageType));

        int totalTitles = service.getTotalTitlesCount();
        int totalCopies = service.getTotalCopiesCount();
        int availCopies = service.getAvailableCopiesCount();
        int activeBorrowed = service.getActiveBorrowedCount();
        int overdueCount = service.getOverdueCount();
        int redTaggedCount = service.getRedTaggedBorrowersCount();

        // 1. Stat Cards
        sb.append("<div class=\"stats-grid\">\n");
        sb.append("  <div class=\"stat-card\">\n");
        sb.append("    <span class=\"stat-label\">Total Book Titles</span>\n");
        sb.append("    <span class=\"stat-value\">").append(totalTitles).append("</span>\n");
        sb.append("    <span class=\"stat-subtext\">").append(totalCopies).append(" physical copies</span>\n");
        sb.append("  </div>\n");

        sb.append("  <div class=\"stat-card\">\n");
        sb.append("    <span class=\"stat-label\">Available to Borrow</span>\n");
        sb.append("    <span class=\"stat-value\" style=\"color: #059669;\">").append(availCopies).append("</span>\n");
        sb.append("    <span class=\"stat-subtext\">Ready for loan/reading</span>\n");
        sb.append("  </div>\n");

        sb.append("  <div class=\"stat-card\">\n");
        sb.append("    <span class=\"stat-label\">Currently Borrowed</span>\n");
        sb.append("    <span class=\"stat-value\" style=\"color: #2563eb;\">").append(activeBorrowed).append("</span>\n");
        sb.append("    <span class=\"stat-subtext\">In circulation with patrons</span>\n");
        sb.append("  </div>\n");

        sb.append("  <div class=\"stat-card alert-card\">\n");
        sb.append("    <span class=\"stat-label\">Overdue Books</span>\n");
        sb.append("    <span class=\"stat-value\">").append(overdueCount).append("</span>\n");
        sb.append("    <span class=\"stat-subtext\">Past return deadline</span>\n");
        sb.append("  </div>\n");

        sb.append("  <div class=\"stat-card redtag-card\">\n");
        sb.append("    <span class=\"stat-label\">&#128681; Red-Tagged Patrons</span>\n");
        sb.append("    <span class=\"stat-value\">").append(redTaggedCount).append("</span>\n");
        sb.append("    <span class=\"stat-subtext\">Restricted loan status</span>\n");
        sb.append("  </div>\n");
        sb.append("</div>\n");

        // 2. Urgent Overdue Alerts with Red-Tag & Violation Counters (No fine columns)
        List<BorrowRecord> overdueRecords = service.getOverdueRecords();
        if (!overdueRecords.isEmpty()) {
            sb.append("<div class=\"card\" style=\"border-left: 5px solid #dc2626;\">\n");
            sb.append("  <div class=\"section-header\" style=\"margin-bottom: 0.8rem;\">\n");
            sb.append("    <div>\n");
            sb.append("      <h2 style=\"color: #b91c1c;\">&#9888;&#65039; Overdue Alert &amp; Red-Tag Tracking</h2>\n");
            sb.append("      <p>Active loans exceeding deadline. Borrowers are automatically red-tagged and violation counters incremented.</p>\n");
            sb.append("    </div>\n");
            sb.append("    <a href=\"/duedates\" class=\"btn btn-sm btn-danger\">Open Due Dates Monitor</a>\n");
            sb.append("  </div>\n");
            sb.append("  <div class=\"table-responsive\">\n");
            sb.append("    <table class=\"data-table\">\n");
            sb.append("      <thead>\n");
            sb.append("        <tr>\n");
            sb.append("          <th>Book Title</th>\n");
            sb.append("          <th>Borrower</th>\n");
            sb.append("          <th>Patron Standing</th>\n");
            sb.append("          <th>Contact</th>\n");
            sb.append("          <th>Due Date</th>\n");
            sb.append("          <th>Days Late</th>\n");
            sb.append("          <th>Action</th>\n");
            sb.append("        </tr>\n");
            sb.append("      </thead>\n");
            sb.append("      <tbody>\n");
            for (BorrowRecord r : overdueRecords) {
                sb.append("        <tr class=\"row-red-tagged\">\n");
                sb.append("          <td><strong>").append(escape(r.getBookTitle())).append("</strong></td>\n");
                sb.append("          <td>").append(escape(r.getBorrowerName())).append("<br><small style=\"color:#5e6677;\">ID: ").append(escape(r.getBorrowerIdNumber())).append("</small></td>\n");
                sb.append("          <td>\n");
                sb.append("            <span class=\"badge-red-tag\">&#128681; RED TAGGED</span><br>\n");
                sb.append("            ").append(renderViolationBadge(r.getBorrowerViolations())).append("\n");
                sb.append("          </td>\n");
                sb.append("          <td>").append(escape(r.getBorrowerContact())).append("</td>\n");
                sb.append("          <td><span style=\"color:#b91c1c; font-weight:700;\">").append(escape(r.getDueDate())).append("</span></td>\n");
                sb.append("          <td><span class=\"badge badge-overdue\">").append(r.getDaysOverdue()).append(" Days Overdue</span></td>\n");
                sb.append("          <td>\n");
                sb.append("            <form action=\"/return\" method=\"POST\" style=\"display:inline;\">\n");
                sb.append("              <input type=\"hidden\" name=\"recordId\" value=\"").append(r.getId()).append("\">\n");
                sb.append("              <button type=\"submit\" class=\"btn btn-sm btn-success\">Process Return</button>\n");
                sb.append("            </form>\n");
                sb.append("          </td>\n");
                sb.append("        </tr>\n");
            }
            sb.append("      </tbody>\n");
            sb.append("    </table>\n");
            sb.append("  </div>\n");
            sb.append("</div>\n");
        }

        // 3. AUTOMATIC LIBRARIAN NOTIFICATION FEED (Pure retrieval reminders, no fines)
        List<LibrarianNotification> notifications = service.getAutomaticLibrarianNotifications(staffFilter);
        sb.append("<div class=\"card\" style=\"border-left: 5px solid var(--accent-gold);\">\n");
        sb.append("  <div class=\"section-header\" style=\"margin-bottom: 0.8rem;\">\n");
        sb.append("    <div>\n");
        sb.append("      <h2>&#128276; Automatic Librarian Notifications &amp; Retrieval Dispatches</h2>\n");
        sb.append("      <p>Real-time automated alert feed assigning overdue retrieval reminders to library staff.</p>\n");
        sb.append("    </div>\n");
        sb.append("    <form action=\"/dashboard\" method=\"GET\" style=\"display:flex; gap:0.5rem; align-items:center;\">\n");
        sb.append("      <select name=\"staffFilter\" style=\"padding:0.4rem 0.7rem; border-radius:4px; font-size:0.85rem; border:1px solid var(--border-color); background-color:var(--bg-input); color:var(--text-main);\">\n");
        sb.append("        <option value=\"ALL\">All Staff Notifications (").append(service.getAutomaticLibrarianNotifications("ALL").size()).append(")</option>\n");
        for (String staff : service.getStaffList()) {
            boolean sel = staff.equalsIgnoreCase(staffFilter);
            sb.append("        <option value=\"").append(escape(staff)).append("\" ").append(sel ? "selected" : "").append(">").append(escape(staff)).append("</option>\n");
        }
        sb.append("      </select>\n");
        sb.append("      <button type=\"submit\" class=\"btn btn-sm btn-secondary\">Filter</button>\n");
        sb.append("    </form>\n");
        sb.append("  </div>\n");

        if (notifications.isEmpty()) {
            sb.append("  <p style=\"color: #059669; padding: 0.8rem 0;\">&#10003; No pending overdue dispatches or notifications for this librarian.</p>\n");
        } else {
            sb.append("  <div class=\"notification-feed\">\n");
            for (LibrarianNotification notif : notifications) {
                String cardClass = "notif-urgent";
                String alertBadge = "<span class=\"badge badge-overdue\">Urgent Action Needed</span>";
                if ("REPEAT_VIOLATOR".equalsIgnoreCase(notif.getAlertLevel())) {
                    cardClass = "notif-repeat";
                    alertBadge = "<span class=\"badge badge-due-soon\">Repeat Violator Notice</span>";
                }

                sb.append("    <div class=\"notification-card ").append(cardClass).append("\">\n");
                sb.append("      <div class=\"notif-content\">\n");
                sb.append("        <div class=\"notif-header\">\n");
                sb.append("          <span class=\"notif-staff-badge\">Assigned To: ").append(escape(notif.getStaffName())).append("</span>\n");
                sb.append("          ").append(alertBadge).append("\n");
                if (notif.isRedTagged()) {
                    sb.append("          <span class=\"badge-red-tag\">&#128681; RED TAGGED</span>\n");
                }
                sb.append("          <span class=\"notif-time\">Auto-Generated: ").append(escape(notif.getGeneratedAt())).append("</span>\n");
                sb.append("        </div>\n");
                sb.append("        <div class=\"notif-text\">").append(escape(notif.getMessage())).append("</div>\n");
                sb.append("      </div>\n");
                sb.append("      <div class=\"notif-actions\">\n");
                sb.append("        <form action=\"/return\" method=\"POST\" style=\"display:inline;\">\n");
                sb.append("          <input type=\"hidden\" name=\"recordId\" value=\"").append(notif.getRecordId()).append("\">\n");
                sb.append("          <button type=\"submit\" class=\"btn btn-sm btn-success\">Process Return</button>\n");
                sb.append("        </form>\n");
                sb.append("      </div>\n");
                sb.append("    </div>\n");
            }
            sb.append("  </div>\n");
        }
        sb.append("</div>\n");

        // 4. Grid for BORROWED / RETURNED (History and Recently)
        sb.append("<div class=\"grid-2\">\n");

        // Recently Borrowed Card
        sb.append("  <div class=\"card\">\n");
        sb.append("    <div class=\"section-header\" style=\"margin-bottom: 0.8rem;\">\n");
        sb.append("      <h2 style=\"font-size: 1.15rem;\">&#128216; Recently Borrowed</h2>\n");
        sb.append("      <a href=\"/records?status=BORROWED\" class=\"btn btn-sm btn-secondary\">View All</a>\n");
        sb.append("    </div>\n");
        List<BorrowRecord> recentBorrowed = service.getRecentBorrowed(5);
        if (recentBorrowed.isEmpty()) {
            sb.append("    <p class=\"empty-state\">No active borrowed books.</p>\n");
        } else {
            sb.append("    <div class=\"table-responsive\">\n");
            sb.append("      <table class=\"data-table\">\n");
            sb.append("        <thead>\n");
            sb.append("          <tr>\n");
            sb.append("            <th>Book</th>\n");
            sb.append("            <th>Borrower</th>\n");
            sb.append("            <th>Standing</th>\n");
            sb.append("            <th>Due Date</th>\n");
            sb.append("            <th>Status</th>\n");
            sb.append("          </tr>\n");
            sb.append("        </thead>\n");
            sb.append("        <tbody>\n");
            for (BorrowRecord r : recentBorrowed) {
                sb.append("          <tr class=\"").append(r.isBorrowerRedTagged() ? "row-red-tagged" : "").append("\">\n");
                sb.append("            <td>").append(escape(r.getBookTitle())).append("</td>\n");
                sb.append("            <td>").append(escape(r.getBorrowerName())).append("</td>\n");
                sb.append("            <td>\n");
                if (r.isBorrowerRedTagged()) {
                    sb.append("              <span class=\"badge-red-tag\">&#128681; Red-Tagged</span>\n");
                } else {
                    sb.append("              ").append(renderViolationBadge(r.getBorrowerViolations())).append("\n");
                }
                sb.append("            </td>\n");
                sb.append("            <td>").append(escape(r.getDueDate())).append("</td>\n");
                sb.append("            <td>");
                if ("OVERDUE".equalsIgnoreCase(r.getStatus()) || r.isCurrentlyOverdue()) {
                    sb.append("<span class=\"badge badge-overdue\">Overdue (+").append(r.getDaysOverdue()).append("d)</span>");
                } else {
                    sb.append("<span class=\"badge badge-borrowed\">Borrowed</span>");
                }
                sb.append("</td>\n");
                sb.append("          </tr>\n");
            }
            sb.append("        </tbody>\n");
            sb.append("      </table>\n");
            sb.append("    </div>\n");
        }
        sb.append("  </div>\n");

        // Recently Returned Card
        sb.append("  <div class=\"card\">\n");
        sb.append("    <div class=\"section-header\" style=\"margin-bottom: 0.8rem;\">\n");
        sb.append("      <h2 style=\"font-size: 1.15rem;\">&#9989; Recently Returned</h2>\n");
        sb.append("      <a href=\"/records?status=RETURNED\" class=\"btn btn-sm btn-secondary\">View History</a>\n");
        sb.append("    </div>\n");
        List<BorrowRecord> recentReturned = service.getRecentReturned(5);
        if (recentReturned.isEmpty()) {
            sb.append("    <p class=\"empty-state\">No returned records yet.</p>\n");
        } else {
            sb.append("    <div class=\"table-responsive\">\n");
            sb.append("      <table class=\"data-table\">\n");
            sb.append("        <thead>\n");
            sb.append("          <tr>\n");
            sb.append("            <th>Book</th>\n");
            sb.append("            <th>Borrower</th>\n");
            sb.append("            <th>Return Date</th>\n");
            sb.append("            <th>Return Status</th>\n");
            sb.append("          </tr>\n");
            sb.append("        </thead>\n");
            sb.append("        <tbody>\n");
            for (BorrowRecord r : recentReturned) {
                sb.append("          <tr>\n");
                sb.append("            <td>").append(escape(r.getBookTitle())).append("</td>\n");
                sb.append("            <td>").append(escape(r.getBorrowerName())).append("</td>\n");
                sb.append("            <td>").append(escape(r.getReturnDate())).append("</td>\n");
                sb.append("            <td>\n");
                if (r.isReturnedLate()) {
                    sb.append("              <span class=\"badge badge-overdue\">Returned Late (+").append(r.getDaysOverdue()).append("d)</span>\n");
                } else {
                    sb.append("              <span class=\"badge badge-available\">Returned On-Time</span>\n");
                }
                sb.append("            </td>\n");
                sb.append("          </tr>\n");
            }
            sb.append("        </tbody>\n");
            sb.append("      </table>\n");
            sb.append("    </div>\n");
        }
        sb.append("  </div>\n");
        sb.append("</div>\n");

        // 5. BOOKS Catalog Quick Search
        sb.append("<div class=\"card\">\n");
        sb.append("  <div class=\"section-header\">\n");
        sb.append("    <div>\n");
        sb.append("      <h2>&#128218; Library Books Inventory (Quick Overview)</h2>\n");
        sb.append("      <p>Search books by title, author, category, or location</p>\n");
        sb.append("    </div>\n");
        sb.append("    <a href=\"/books\" class=\"btn btn-primary\">Open Full Catalog</a>\n");
        sb.append("  </div>\n");

        sb.append("  <div class=\"filter-toolbar\">\n");
        sb.append("    <form action=\"/books\" method=\"GET\" class=\"filter-form\">\n");
        sb.append("      <input type=\"text\" name=\"q\" placeholder=\"Search book title, author, keyword...\">\n");
        sb.append("      <select name=\"category\">\n");
        sb.append("        <option value=\"ALL\">All Categories</option>\n");
        for (String cat : service.getAllCategories()) {
            sb.append("        <option value=\"").append(escape(cat)).append("\">").append(escape(cat)).append("</option>\n");
        }
        sb.append("      </select>\n");
        sb.append("      <select name=\"availability\">\n");
        sb.append("        <option value=\"ALL\">All Availability</option>\n");
        sb.append("        <option value=\"AVAILABLE\">Available Only</option>\n");
        sb.append("        <option value=\"BORROWED\">Borrowed Only</option>\n");
        sb.append("      </select>\n");
        sb.append("      <button type=\"submit\" class=\"btn btn-primary\">Search Books</button>\n");
        sb.append("    </form>\n");
        sb.append("  </div>\n");

        List<Book> topBooks = service.getAllBooks();
        if (topBooks.size() > 6) topBooks = topBooks.subList(0, 6);
        sb.append("  <div class=\"table-responsive\">\n");
        sb.append("    <table class=\"data-table\">\n");
        sb.append("      <thead>\n");
        sb.append("        <tr>\n");
        sb.append("          <th>ID</th>\n");
        sb.append("          <th>Title</th>\n");
        sb.append("          <th>Author</th>\n");
        sb.append("          <th>Category</th>\n");
        sb.append("          <th>Location</th>\n");
        sb.append("          <th>Available Copies</th>\n");
        sb.append("          <th>Action</th>\n");
        sb.append("        </tr>\n");
        sb.append("      </thead>\n");
        sb.append("      <tbody>\n");
        for (Book b : topBooks) {
            sb.append("        <tr>\n");
            sb.append("          <td>#").append(b.getId()).append("</td>\n");
            sb.append("          <td><strong>").append(escape(b.getTitle())).append("</strong></td>\n");
            sb.append("          <td>").append(escape(b.getAuthor())).append("</td>\n");
            sb.append("          <td>").append(escape(b.getCategory())).append("</td>\n");
            sb.append("          <td>").append(escape(b.getShelfLocation())).append("</td>\n");
            sb.append("          <td>\n");
            if (b.isAvailable()) {
                sb.append("            <span class=\"badge badge-available\">").append(b.getAvailableCopies()).append(" of ").append(b.getTotalCopies()).append(" Avail</span>\n");
            } else {
                sb.append("            <span class=\"badge badge-overdue\">0 Copies Avail</span>\n");
            }
            sb.append("          </td>\n");
            sb.append("          <td>\n");
            if (b.isAvailable()) {
                sb.append("            <a href=\"/borrow?bookId=").append(b.getId()).append("\" class=\"btn btn-sm btn-primary\">Borrow</a>\n");
            } else {
                sb.append("            <span style=\"color:#8c8275; font-size:0.8rem;\">Out of Stock</span>\n");
            }
            sb.append("          </td>\n");
            sb.append("        </tr>\n");
        }
        sb.append("      </tbody>\n");
        sb.append("    </table>\n");
        sb.append("  </div>\n");
        sb.append("</div>\n");

        sb.append(getFooter(service));
        return sb.toString();
    }

    // --- BOOKS CATALOG VIEW ---
    public static String renderBooksCatalog(LibraryService service, String q, String category, String availability, String message, String messageType) {
        StringBuilder sb = new StringBuilder();
        sb.append(getHeader(service, "books", "/books", message, messageType));

        List<Book> books = service.searchBooks(q, category, availability);

        sb.append("<div class=\"section-header\">\n");
        sb.append("  <div>\n");
        sb.append("    <h2>&#128218; Books Management &amp; Catalog</h2>\n");
        sb.append("    <p>Browse, search, edit, and borrow books in the provincial collection</p>\n");
        sb.append("  </div>\n");
        sb.append("  <a href=\"/books/add\" class=\"btn btn-primary\">&#10133; Add New Book</a>\n");
        sb.append("</div>\n");

        sb.append("<div class=\"filter-toolbar\">\n");
        sb.append("  <form action=\"/books\" method=\"GET\" class=\"filter-form\">\n");
        sb.append("    <input type=\"text\" name=\"q\" value=\"").append(escape(q != null ? q : "")).append("\" placeholder=\"Search title, author, category, ISBN, shelf...\">\n");
        sb.append("    <select name=\"category\">\n");
        sb.append("      <option value=\"ALL\">All Categories</option>\n");
        for (String cat : service.getAllCategories()) {
            boolean sel = cat.equalsIgnoreCase(category);
            sb.append("      <option value=\"").append(escape(cat)).append("\" ").append(sel ? "selected" : "").append(">").append(escape(cat)).append("</option>\n");
        }
        sb.append("    </select>\n");
        sb.append("    <select name=\"availability\">\n");
        sb.append("      <option value=\"ALL\" ").append("ALL".equalsIgnoreCase(availability) ? "selected" : "").append(">All Status</option>\n");
        sb.append("      <option value=\"AVAILABLE\" ").append("AVAILABLE".equalsIgnoreCase(availability) ? "selected" : "").append(">Available</option>\n");
        sb.append("      <option value=\"BORROWED\" ").append("BORROWED".equalsIgnoreCase(availability) ? "selected" : "").append(">Has Borrowed Copies</option>\n");
        sb.append("    </select>\n");
        sb.append("    <button type=\"submit\" class=\"btn btn-primary\">Filter / Search</button>\n");
        if ((q != null && !q.isEmpty()) || (category != null && !category.equals("ALL")) || (availability != null && !availability.equals("ALL"))) {
            sb.append("    <a href=\"/books\" class=\"btn btn-secondary\">Reset</a>\n");
        }
        sb.append("  </form>\n");
        sb.append("</div>\n");

        if (books.isEmpty()) {
            sb.append("<div class=\"card\">\n");
            sb.append("  <div class=\"empty-state\">\n");
            sb.append("    <h3>No books found matching your criteria</h3>\n");
            sb.append("    <p>Try refining your search terms or clear filters.</p>\n");
            sb.append("  </div>\n");
            sb.append("</div>\n");
        } else {
            sb.append("<div class=\"card\">\n");
            sb.append("  <div class=\"table-responsive\">\n");
            sb.append("    <table class=\"data-table\">\n");
            sb.append("      <thead>\n");
            sb.append("        <tr>\n");
            sb.append("          <th>ID</th>\n");
            sb.append("          <th>Book Code / ISBN</th>\n");
            sb.append("          <th>Title</th>\n");
            sb.append("          <th>Author</th>\n");
            sb.append("          <th>Category</th>\n");
            sb.append("          <th>Location</th>\n");
            sb.append("          <th>Copies</th>\n");
            sb.append("          <th>Status</th>\n");
            sb.append("          <th>Actions</th>\n");
            sb.append("        </tr>\n");
            sb.append("      </thead>\n");
            sb.append("      <tbody>\n");
            for (Book b : books) {
                sb.append("        <tr>\n");
                sb.append("          <td>#").append(b.getId()).append("</td>\n");
                sb.append("          <td><code>").append(escape(b.getIsbn())).append("</code></td>\n");
                sb.append("          <td><strong>").append(escape(b.getTitle())).append("</strong></td>\n");
                sb.append("          <td>").append(escape(b.getAuthor())).append("</td>\n");
                sb.append("          <td>").append(escape(b.getCategory())).append("</td>\n");
                sb.append("          <td>").append(escape(b.getShelfLocation())).append("</td>\n");
                sb.append("          <td>").append(b.getAvailableCopies()).append(" / ").append(b.getTotalCopies()).append("</td>\n");
                sb.append("          <td>\n");
                if (b.isAvailable()) {
                    sb.append("            <span class=\"badge badge-available\">Available</span>\n");
                } else {
                    sb.append("            <span class=\"badge badge-overdue\">Unavailable</span>\n");
                }
                sb.append("          </td>\n");
                sb.append("          <td>\n");
                sb.append("            <div style=\"display:flex; gap:0.4rem;\">\n");
                if (b.isAvailable()) {
                    sb.append("              <a href=\"/borrow?bookId=").append(b.getId()).append("\" class=\"btn btn-sm btn-primary\">Borrow</a>\n");
                }
                sb.append("              <a href=\"/books/edit?id=").append(b.getId()).append("\" class=\"btn btn-sm btn-secondary\">Edit</a>\n");
                sb.append("              <form action=\"/books/delete\" method=\"POST\" style=\"display:inline;\">\n");
                sb.append("                <input type=\"hidden\" name=\"id\" value=\"").append(b.getId()).append("\">\n");
                sb.append("                <button type=\"submit\" class=\"btn btn-sm btn-danger\">Delete</button>\n");
                sb.append("              </form>\n");
                sb.append("            </div>\n");
                sb.append("          </td>\n");
                sb.append("        </tr>\n");
            }
            sb.append("      </tbody>\n");
            sb.append("    </table>\n");
            sb.append("  </div>\n");
            sb.append("</div>\n");
        }

        sb.append(getFooter(service));
        return sb.toString();
    }

    // --- BORROWED / RETURNED HISTORY VIEW ---
    public static String renderRecordsHistory(LibraryService service, String statusFilter, String message, String messageType) {
        StringBuilder sb = new StringBuilder();
        sb.append(getHeader(service, "records", "/records", message, messageType));

        List<BorrowRecord> records = service.getAllRecords(statusFilter);

        sb.append("<div class=\"section-header\">\n");
        sb.append("  <div>\n");
        sb.append("    <h2>&#128257; Borrowed &amp; Returned Transactions (Full History)</h2>\n");
        sb.append("    <p>Complete audit log with Borrower Violation Counters and Red Tag status tracking</p>\n");
        sb.append("  </div>\n");
        sb.append("</div>\n");

        sb.append("<div class=\"filter-toolbar\">\n");
        sb.append("  <form action=\"/records\" method=\"GET\" class=\"filter-form\">\n");
        sb.append("    <select name=\"status\">\n");
        sb.append("      <option value=\"ALL\" ").append("ALL".equalsIgnoreCase(statusFilter) ? "selected" : "").append(">All Transaction Records</option>\n");
        sb.append("      <option value=\"BORROWED\" ").append("BORROWED".equalsIgnoreCase(statusFilter) ? "selected" : "").append(">Currently Borrowed (Active)</option>\n");
        sb.append("      <option value=\"RETURNED\" ").append("RETURNED".equalsIgnoreCase(statusFilter) ? "selected" : "").append(">Returned (History)</option>\n");
        sb.append("      <option value=\"OVERDUE\" ").append("OVERDUE".equalsIgnoreCase(statusFilter) ? "selected" : "").append(">Overdue Records Only</option>\n");
        sb.append("    </select>\n");
        sb.append("    <button type=\"submit\" class=\"btn btn-primary\">Filter Log</button>\n");
        sb.append("  </form>\n");
        sb.append("</div>\n");

        if (records.isEmpty()) {
            sb.append("<div class=\"card\">\n");
            sb.append("  <div class=\"empty-state\">\n");
            sb.append("    <h3>No records found for the selected status</h3>\n");
            sb.append("  </div>\n");
            sb.append("</div>\n");
        } else {
            sb.append("<div class=\"card\">\n");
            sb.append("  <div class=\"table-responsive\">\n");
            sb.append("    <table class=\"data-table\">\n");
            sb.append("      <thead>\n");
            sb.append("        <tr>\n");
            sb.append("          <th>Rec #</th>\n");
            sb.append("          <th>Book Title</th>\n");
            sb.append("          <th>Borrower</th>\n");
            sb.append("          <th>Violation Standing</th>\n");
            sb.append("          <th>Borrow Date</th>\n");
            sb.append("          <th>Due Date</th>\n");
            sb.append("          <th>Return Date</th>\n");
            sb.append("          <th>Staff In-Charge</th>\n");
            sb.append("          <th>Status</th>\n");
            sb.append("          <th>Action</th>\n");
            sb.append("        </tr>\n");
            sb.append("      </thead>\n");
            sb.append("      <tbody>\n");
            for (BorrowRecord r : records) {
                sb.append("        <tr class=\"").append(r.isBorrowerRedTagged() ? "row-red-tagged" : "").append("\">\n");
                sb.append("          <td>#").append(r.getId()).append("</td>\n");
                sb.append("          <td><strong>").append(escape(r.getBookTitle())).append("</strong></td>\n");
                sb.append("          <td>").append(escape(r.getBorrowerName())).append("<br><small style=\"color:#5e6677;\">ID: ").append(escape(r.getBorrowerIdNumber())).append(" (").append(escape(r.getBorrowerType())).append(")</small></td>\n");
                sb.append("          <td>\n");
                if (r.isBorrowerRedTagged()) {
                    sb.append("            <span class=\"badge-red-tag\">&#128681; RED TAGGED</span><br>\n");
                }
                sb.append("            ").append(renderViolationBadge(r.getBorrowerViolations())).append("\n");
                sb.append("          </td>\n");
                sb.append("          <td>").append(escape(r.getBorrowDate())).append("</td>\n");
                sb.append("          <td>").append(escape(r.getDueDate())).append("</td>\n");
                sb.append("          <td>").append(r.getReturnDate() != null ? escape(r.getReturnDate()) : "<span style=\"color:#8c8275;\">&mdash;</span>").append("</td>\n");
                sb.append("          <td><small>").append(escape(r.getAssignedStaff())).append("</small></td>\n");
                sb.append("          <td>\n");
                if (r.isReturned()) {
                    if (r.isReturnedLate()) {
                        sb.append("            <span class=\"badge badge-overdue\">Returned Late (+").append(r.getDaysOverdue()).append("d)</span>\n");
                    } else {
                        sb.append("            <span class=\"badge badge-returned\">Returned On-Time</span>\n");
                    }
                } else if (r.isCurrentlyOverdue() || "OVERDUE".equalsIgnoreCase(r.getStatus())) {
                    sb.append("            <span class=\"badge badge-overdue\">Overdue (+").append(r.getDaysOverdue()).append("d)</span>\n");
                } else {
                    sb.append("            <span class=\"badge badge-borrowed\">Borrowed</span>\n");
                }
                sb.append("          </td>\n");
                sb.append("          <td>\n");
                if (!r.isReturned()) {
                    sb.append("            <form action=\"/return\" method=\"POST\" style=\"display:inline;\">\n");
                    sb.append("              <input type=\"hidden\" name=\"recordId\" value=\"").append(r.getId()).append("\">\n");
                    sb.append("              <button type=\"submit\" class=\"btn btn-sm btn-success\">Process Return</button>\n");
                    sb.append("            </form>\n");
                } else {
                    sb.append("            <span style=\"color:#059669; font-weight:600; font-size:0.8rem;\">&#10003; Settled</span>\n");
                }
                sb.append("          </td>\n");
                sb.append("        </tr>\n");
            }
            sb.append("      </tbody>\n");
            sb.append("    </table>\n");
            sb.append("  </div>\n");
            sb.append("</div>\n");
        }

        sb.append(getFooter(service));
        return sb.toString();
    }

    // --- DUE DATES MONITOR VIEW ---
    public static String renderDueDatesMonitor(LibraryService service, String message, String messageType) {
        StringBuilder sb = new StringBuilder();
        sb.append(getHeader(service, "duedates", "/duedates", message, messageType));

        int dueSoonDays = service.getDueSoonDays();
        List<BorrowRecord> overdueRecords = service.getOverdueRecords();
        List<BorrowRecord> dueSoonRecords = service.getDueSoonRecords(dueSoonDays);

        sb.append("<div class=\"section-header\">\n");
        sb.append("  <div>\n");
        sb.append("    <h2>&#9200; Due Dates &amp; Overdue Monitor</h2>\n");
        sb.append("    <p>Track loan deadlines and monitor Red-Tagged repeat violators</p>\n");
        sb.append("  </div>\n");
        sb.append("</div>\n");

        // Overdue Section (No fine column)
        sb.append("<div class=\"card\" style=\"border-left: 5px solid #dc2626;\">\n");
        sb.append("  <div class=\"card-title\" style=\"color:#b91c1c;\">&#9888;&#65039; Overdue Books &amp; Red-Tagged Borrowers</div>\n");
        if (overdueRecords.isEmpty()) {
            sb.append("  <p style=\"color: #059669; padding: 1rem 0;\">&#10003; Great! There are no overdue books at this time.</p>\n");
        } else {
            sb.append("  <div class=\"table-responsive\">\n");
            sb.append("    <table class=\"data-table\">\n");
            sb.append("      <thead>\n");
            sb.append("        <tr>\n");
            sb.append("          <th>Book Title</th>\n");
            sb.append("          <th>Borrower</th>\n");
            sb.append("          <th>Violation Status</th>\n");
            sb.append("          <th>Contact</th>\n");
            sb.append("          <th>Due Date</th>\n");
            sb.append("          <th>Days Late</th>\n");
            sb.append("          <th>Notification Assigned</th>\n");
            sb.append("          <th>Action</th>\n");
            sb.append("        </tr>\n");
            sb.append("      </thead>\n");
            sb.append("      <tbody>\n");
            for (BorrowRecord r : overdueRecords) {
                sb.append("        <tr class=\"row-red-tagged\">\n");
                sb.append("          <td><strong>").append(escape(r.getBookTitle())).append("</strong></td>\n");
                sb.append("          <td>").append(escape(r.getBorrowerName())).append(" (").append(escape(r.getBorrowerType())).append(")</td>\n");
                sb.append("          <td>\n");
                sb.append("            <span class=\"badge-red-tag\">&#128681; RED TAGGED</span><br>\n");
                sb.append("            ").append(renderViolationBadge(r.getBorrowerViolations())).append("\n");
                sb.append("          </td>\n");
                sb.append("          <td>").append(escape(r.getBorrowerContact())).append("</td>\n");
                sb.append("          <td><strong style=\"color:#dc2626;\">").append(escape(r.getDueDate())).append("</strong></td>\n");
                sb.append("          <td><span class=\"badge badge-overdue\">").append(r.getDaysOverdue()).append(" Days Late</span></td>\n");
                sb.append("          <td><small style=\"color:var(--primary); font-weight:600;\">&#128276; ").append(escape(r.getAssignedStaff())).append("</small></td>\n");
                sb.append("          <td>\n");
                sb.append("            <form action=\"/return\" method=\"POST\" style=\"display:inline;\">\n");
                sb.append("              <input type=\"hidden\" name=\"recordId\" value=\"").append(r.getId()).append("\">\n");
                sb.append("              <button type=\"submit\" class=\"btn btn-sm btn-success\">Process Return</button>\n");
                sb.append("            </form>\n");
                sb.append("          </td>\n");
                sb.append("        </tr>\n");
            }
            sb.append("      </tbody>\n");
            sb.append("    </table>\n");
            sb.append("  </div>\n");
        }
        sb.append("</div>\n");

        // Due Soon (Within configured Days)
        sb.append("<div class=\"card\" style=\"border-left: 5px solid #d97706;\">\n");
        sb.append("  <div class=\"card-title\" style=\"color:#b45309;\">&#9203; Due Soon (Due in Next ").append(dueSoonDays).append(" Day(s))</div>\n");
        if (dueSoonRecords.isEmpty()) {
            sb.append("  <p style=\"color: var(--text-muted); padding: 1rem 0;\">No books due in the next ").append(dueSoonDays).append(" day(s).</p>\n");
        } else {
            sb.append("  <div class=\"table-responsive\">\n");
            sb.append("    <table class=\"data-table\">\n");
            sb.append("      <thead>\n");
            sb.append("        <tr>\n");
            sb.append("          <th>Book Title</th>\n");
            sb.append("          <th>Borrower</th>\n");
            sb.append("          <th>Standing</th>\n");
            sb.append("          <th>Due Date</th>\n");
            sb.append("          <th>Time Remaining</th>\n");
            sb.append("          <th>Assigned Staff</th>\n");
            sb.append("          <th>Action</th>\n");
            sb.append("        </tr>\n");
            sb.append("      </thead>\n");
            sb.append("      <tbody>\n");
            for (BorrowRecord r : dueSoonRecords) {
                long remaining = r.getDaysRemaining();
                String label = remaining == 0 ? "DUE TODAY" : "Due in " + remaining + " day(s)";
                sb.append("        <tr>\n");
                sb.append("          <td><strong>").append(escape(r.getBookTitle())).append("</strong></td>\n");
                sb.append("          <td>").append(escape(r.getBorrowerName())).append("</td>\n");
                sb.append("          <td>").append(renderViolationBadge(r.getBorrowerViolations())).append("</td>\n");
                sb.append("          <td>").append(escape(r.getDueDate())).append("</td>\n");
                sb.append("          <td><span class=\"badge badge-due-soon\">").append(label).append("</span></td>\n");
                sb.append("          <td><small>").append(escape(r.getAssignedStaff())).append("</small></td>\n");
                sb.append("          <td>\n");
                sb.append("            <form action=\"/return\" method=\"POST\" style=\"display:inline;\">\n");
                sb.append("              <input type=\"hidden\" name=\"recordId\" value=\"").append(r.getId()).append("\">\n");
                sb.append("              <button type=\"submit\" class=\"btn btn-sm btn-success\">Process Return</button>\n");
                sb.append("            </form>\n");
                sb.append("          </td>\n");
                sb.append("        </tr>\n");
            }
            sb.append("      </tbody>\n");
            sb.append("    </table>\n");
            sb.append("  </div>\n");
        }
        sb.append("</div>\n");

        sb.append(getFooter(service));
        return sb.toString();
    }

    // --- ADD BOOK FORM VIEW ---
    public static String renderAddBookForm(LibraryService service, String message, String messageType) {
        StringBuilder sb = new StringBuilder();
        sb.append(getHeader(service, "addbook", "/books/add", message, messageType));

        sb.append("<div class=\"card form-card\">\n");
        sb.append("  <div class=\"section-header\" style=\"border-bottom: 1px solid var(--border-light); padding-bottom: 0.8rem;\">\n");
        sb.append("    <div>\n");
        sb.append("      <h2>&#10133; Add New Book to Catalog</h2>\n");
        sb.append("      <p>Register new physical book inventory in the library records</p>\n");
        sb.append("    </div>\n");
        sb.append("  </div>\n");

        sb.append("  <form action=\"/books/add\" method=\"POST\">\n");
        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"isbn\">Book Code / ISBN *</label>\n");
        sb.append("        <input type=\"text\" id=\"isbn\" name=\"isbn\" required placeholder=\"e.g. CNPL-LIT-011\">\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"category\">Category / Genre *</label>\n");
        sb.append("        <select id=\"category\" name=\"category\" required>\n");
        sb.append("          <option value=\"Local History\">Local History</option>\n");
        sb.append("          <option value=\"Filipiniana\">Filipiniana</option>\n");
        sb.append("          <option value=\"Literature\">Literature</option>\n");
        sb.append("          <option value=\"Computer Science\">Computer Science</option>\n");
        sb.append("          <option value=\"Law &amp; Governance\">Law &amp; Governance</option>\n");
        sb.append("          <option value=\"Natural Science\">Natural Science</option>\n");
        sb.append("          <option value=\"Cultural Studies\">Cultural Studies</option>\n");
        sb.append("          <option value=\"General Reference\">General Reference</option>\n");
        sb.append("        </select>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-group\">\n");
        sb.append("      <label for=\"title\">Book Title *</label>\n");
        sb.append("      <input type=\"text\" id=\"title\" name=\"title\" required placeholder=\"e.g. The Heritage and Culture of Camarines Norte\">\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-group\">\n");
        sb.append("      <label for=\"author\">Author(s) *</label>\n");
        sb.append("      <input type=\"text\" id=\"author\" name=\"author\" required placeholder=\"e.g. Dr. Ramon Imperial\">\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"publisher\">Publisher</label>\n");
        sb.append("        <input type=\"text\" id=\"publisher\" name=\"publisher\" placeholder=\"e.g. Bicol Heritage Press\">\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"pubYear\">Publication Year</label>\n");
        sb.append("        <input type=\"number\" id=\"pubYear\" name=\"publicationYear\" min=\"1800\" max=\"2099\" value=\"2024\">\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"shelf\">Shelf Location / Call Number *</label>\n");
        sb.append("        <input type=\"text\" id=\"shelf\" name=\"shelfLocation\" required placeholder=\"e.g. Filipiniana Sec. F-3\">\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"totalCopies\">Total Copies *</label>\n");
        sb.append("        <input type=\"number\" id=\"totalCopies\" name=\"totalCopies\" min=\"1\" max=\"100\" value=\"3\" required>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-actions\">\n");
        sb.append("      <a href=\"/books\" class=\"btn btn-secondary\">Cancel</a>\n");
        sb.append("      <button type=\"submit\" class=\"btn btn-primary\">Save Book to Database</button>\n");
        sb.append("    </div>\n");
        sb.append("  </form>\n");
        sb.append("</div>\n");

        sb.append(getFooter(service));
        return sb.toString();
    }

    // --- EDIT BOOK FORM VIEW ---
    public static String renderEditBookForm(LibraryService service, Book book, String message, String messageType) {
        StringBuilder sb = new StringBuilder();
        sb.append(getHeader(service, "books", "/books/edit?id=" + book.getId(), message, messageType));

        sb.append("<div class=\"card form-card\">\n");
        sb.append("  <div class=\"section-header\" style=\"border-bottom: 1px solid var(--border-light); padding-bottom: 0.8rem;\">\n");
        sb.append("    <div>\n");
        sb.append("      <h2>&#9998; Edit Book Information</h2>\n");
        sb.append("      <p>Updating Book ID #").append(book.getId()).append("</p>\n");
        sb.append("    </div>\n");
        sb.append("  </div>\n");

        sb.append("  <form action=\"/books/edit\" method=\"POST\">\n");
        sb.append("    <input type=\"hidden\" name=\"id\" value=\"").append(book.getId()).append("\">\n");

        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"isbn\">Book Code / ISBN</label>\n");
        sb.append("        <input type=\"text\" id=\"isbn\" name=\"isbn\" value=\"").append(escape(book.getIsbn())).append("\" required>\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"category\">Category</label>\n");
        sb.append("        <input type=\"text\" id=\"category\" name=\"category\" value=\"").append(escape(book.getCategory())).append("\" required>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-group\">\n");
        sb.append("      <label for=\"title\">Book Title</label>\n");
        sb.append("      <input type=\"text\" id=\"title\" name=\"title\" value=\"").append(escape(book.getTitle())).append("\" required>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-group\">\n");
        sb.append("      <label for=\"author\">Author(s)</label>\n");
        sb.append("      <input type=\"text\" id=\"author\" name=\"author\" value=\"").append(escape(book.getAuthor())).append("\" required>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"publisher\">Publisher</label>\n");
        sb.append("        <input type=\"text\" id=\"publisher\" name=\"publisher\" value=\"").append(escape(book.getPublisher())).append("\">\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"pubYear\">Publication Year</label>\n");
        sb.append("        <input type=\"number\" id=\"pubYear\" name=\"publicationYear\" value=\"").append(book.getPublicationYear()).append("\">\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"shelf\">Shelf Location</label>\n");
        sb.append("        <input type=\"text\" id=\"shelf\" name=\"shelfLocation\" value=\"").append(escape(book.getShelfLocation())).append("\" required>\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"totalCopies\">Total Copies</label>\n");
        sb.append("        <input type=\"number\" id=\"totalCopies\" name=\"totalCopies\" min=\"1\" value=\"").append(book.getTotalCopies()).append("\" required>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-actions\">\n");
        sb.append("      <a href=\"/books\" class=\"btn btn-secondary\">Cancel</a>\n");
        sb.append("      <button type=\"submit\" class=\"btn btn-primary\">Update Changes</button>\n");
        sb.append("    </div>\n");
        sb.append("  </form>\n");
        sb.append("</div>\n");

        sb.append(getFooter(service));
        return sb.toString();
    }

    // --- BORROW BOOK FORM VIEW ---
    public static String renderBorrowForm(Book book, LibraryService service, String message, String messageType) {
        StringBuilder sb = new StringBuilder();
        sb.append(getHeader(service, "books", "/borrow?bookId=" + book.getId(), message, messageType));

        LocalDate today = LocalDate.now();
        int loanDays = service.getDefaultLoanDays();
        LocalDate defaultDueDate = today.plusDays(loanDays);

        sb.append("<div class=\"card form-card\">\n");
        sb.append("  <div class=\"section-header\" style=\"border-bottom: 1px solid var(--border-light); padding-bottom: 0.8rem;\">\n");
        sb.append("    <div>\n");
        sb.append("      <h2>&#128214; Issue Book Loan (Borrow Transaction)</h2>\n");
        sb.append("      <p>Record borrower information, due date, and verify borrower standing in the overhauled system</p>\n");
        sb.append("    </div>\n");
        sb.append("  </div>\n");

        // Red Tag Policy Notice
        sb.append("  <div class=\"policy-notice\">\n");
        sb.append("    <strong>&#128712; Library Policy:</strong> Patrons who are <strong>&#128681; Red-Tagged</strong> (having active overdue books or ").append(service.getRedTagViolationThreshold()).append("+ violation records) must return outstanding overdue copies before being granted additional borrowing privileges.\n");
        sb.append("  </div>\n");

        // Selected book summary
        sb.append("  <div class=\"details-box\">\n");
        sb.append("    <div class=\"details-row\"><span class=\"details-label\">Book Title:</span><span class=\"details-val\">").append(escape(book.getTitle())).append("</span></div>\n");
        sb.append("    <div class=\"details-row\"><span class=\"details-label\">Author:</span><span>").append(escape(book.getAuthor())).append("</span></div>\n");
        sb.append("    <div class=\"details-row\"><span class=\"details-label\">Category &amp; Location:</span><span>").append(escape(book.getCategory())).append(" &bull; ").append(escape(book.getShelfLocation())).append("</span></div>\n");
        sb.append("    <div class=\"details-row\"><span class=\"details-label\">Available Copies:</span><span class=\"badge badge-available\">").append(book.getAvailableCopies()).append(" copy remaining</span></div>\n");
        sb.append("  </div>\n");

        sb.append("  <form action=\"/borrow\" method=\"POST\">\n");
        sb.append("    <input type=\"hidden\" name=\"bookId\" value=\"").append(book.getId()).append("\">\n");

        sb.append("    <div class=\"form-group\">\n");
        sb.append("      <label for=\"borrowerName\">Borrower Full Name *</label>\n");
        sb.append("      <input type=\"text\" id=\"borrowerName\" name=\"borrowerName\" required placeholder=\"e.g. Maria Clara Santos\">\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"borrowerType\">Patron Classification *</label>\n");
        sb.append("        <select id=\"borrowerType\" name=\"borrowerType\" required>\n");
        sb.append("          <option value=\"Student\">Student</option>\n");
        sb.append("          <option value=\"Teacher\">Teacher / Faculty</option>\n");
        sb.append("          <option value=\"Researcher\">Researcher</option>\n");
        sb.append("          <option value=\"Staff\">Government / Library Staff</option>\n");
        sb.append("          <option value=\"General Public\">General Public / Citizen</option>\n");
        sb.append("        </select>\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"idNumber\">School / Government ID No. *</label>\n");
        sb.append("        <input type=\"text\" id=\"idNumber\" name=\"idNumber\" required placeholder=\"e.g. STU-2026-1029\">\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"contact\">Contact Number / Email *</label>\n");
        sb.append("        <input type=\"text\" id=\"contact\" name=\"contact\" required placeholder=\"e.g. 0917-000-0000\">\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"assignedStaff\">Assigned Staff / Librarian *</label>\n");
        sb.append("        <select id=\"assignedStaff\" name=\"assignedStaff\" required>\n");
        for (String staff : service.getStaffList()) {
            sb.append("          <option value=\"").append(escape(staff)).append("\">").append(escape(staff)).append("</option>\n");
        }
        sb.append("        </select>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"borrowDate\">Borrow Date *</label>\n");
        sb.append("        <input type=\"date\" id=\"borrowDate\" name=\"borrowDate\" value=\"").append(today.toString()).append("\" required>\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"dueDate\">Return Due Date *</label>\n");
        sb.append("        <input type=\"date\" id=\"dueDate\" name=\"dueDate\" value=\"").append(defaultDueDate.toString()).append("\" required>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-actions\">\n");
        sb.append("      <a href=\"/books\" class=\"btn btn-secondary\">Cancel</a>\n");
        sb.append("      <button type=\"submit\" class=\"btn btn-primary\">Confirm Loan &amp; Issue Receipt</button>\n");
        sb.append("    </div>\n");
        sb.append("  </form>\n");
        sb.append("</div>\n");

        sb.append(getFooter(service));
        return sb.toString();
    }

    // --- SETTINGS VIEW (Appearance Light/Dark Mode & Circulation Rules) ---
    public static String renderSettings(LibraryService service, String message, String messageType) {
        StringBuilder sb = new StringBuilder();
        sb.append(getHeader(service, "settings", "/settings", message, messageType));

        boolean isDark = service.isDarkMode();
        int defaultLoanDays = service.getDefaultLoanDays();
        int dueSoonDays = service.getDueSoonDays();
        int redTagThreshold = service.getRedTagViolationThreshold();
        String libraryName = service.getLibraryName();
        String terminalLocation = service.getTerminalLocation();

        sb.append("<div class=\"section-header\">\n");
        sb.append("  <div>\n");
        sb.append("    <h2>&#9881;&#65039; System Settings &amp; Preferences</h2>\n");
        sb.append("    <p>Configure visual theme (Light / Dark Mode), loan policies, and localized terminal preferences</p>\n");
        sb.append("  </div>\n");
        sb.append("</div>\n");

        sb.append("<div class=\"card form-card\">\n");
        sb.append("  <form action=\"/settings\" method=\"POST\">\n");

        // Appearance Section
        sb.append("    <div class=\"card-title\">&#127912; Appearance &amp; Theme Mode</div>\n");
        sb.append("    <p style=\"color: var(--text-muted); font-size: 0.88rem; margin-bottom: 0.8rem;\">Choose between the classic Warm Cream Light Mode or low-glare Dark Mode. Saved locally in SQLite.</p>\n");
        sb.append("    <div class=\"theme-options\" style=\"margin-bottom: 1.75rem;\">\n");

        // Light Mode Option
        sb.append("      <label class=\"theme-label\">\n");
        sb.append("        <input type=\"radio\" name=\"theme\" value=\"light\" class=\"theme-radio\" ").append(!isDark ? "checked" : "").append(">\n");
        sb.append("        <div class=\"theme-option-card\">\n");
        sb.append("          <div class=\"theme-option-head\">\n");
        sb.append("            <span>&#9728;&#65039; Light Mode</span>\n");
        sb.append("            <span class=\"badge ").append(!isDark ? "badge-available" : "badge-returned").append("\">").append(!isDark ? "Active" : "Select").append("</span>\n");
        sb.append("          </div>\n");
        sb.append("          <div class=\"theme-swatch theme-swatch-light\">\n");
        sb.append("            <div class=\"swatch-bar\"></div>\n");
        sb.append("            <div class=\"swatch-body\"><div class=\"swatch-box\"></div><div class=\"swatch-box\"></div></div>\n");
        sb.append("          </div>\n");
        sb.append("        </div>\n");
        sb.append("      </label>\n");

        // Dark Mode Option
        sb.append("      <label class=\"theme-label\">\n");
        sb.append("        <input type=\"radio\" name=\"theme\" value=\"dark\" class=\"theme-radio\" ").append(isDark ? "checked" : "").append(">\n");
        sb.append("        <div class=\"theme-option-card\">\n");
        sb.append("          <div class=\"theme-option-head\">\n");
        sb.append("            <span>&#127769; Dark Mode</span>\n");
        sb.append("            <span class=\"badge ").append(isDark ? "badge-available" : "badge-returned").append("\">").append(isDark ? "Active" : "Select").append("</span>\n");
        sb.append("          </div>\n");
        sb.append("          <div class=\"theme-swatch theme-swatch-dark\">\n");
        sb.append("            <div class=\"swatch-bar\"></div>\n");
        sb.append("            <div class=\"swatch-body\"><div class=\"swatch-box\"></div><div class=\"swatch-box\"></div></div>\n");
        sb.append("          </div>\n");
        sb.append("        </div>\n");
        sb.append("      </label>\n");

        sb.append("    </div>\n");

        // Circulation & Tracking Rules Section
        sb.append("    <div class=\"card-title\" style=\"padding-top: 1rem; border-top: 1px solid var(--border-light);\">&#128214; Circulation &amp; Overdue Tracking Policies</div>\n");
        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"defaultLoanDays\">Default Borrow Period (Days) *</label>\n");
        sb.append("        <input type=\"number\" id=\"defaultLoanDays\" name=\"defaultLoanDays\" min=\"1\" max=\"60\" value=\"").append(defaultLoanDays).append("\" required>\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"dueSoonDays\">Due Soon Alert Window (Days) *</label>\n");
        sb.append("        <input type=\"number\" id=\"dueSoonDays\" name=\"dueSoonDays\" min=\"1\" max=\"14\" value=\"").append(dueSoonDays).append("\" required>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-group\">\n");
        sb.append("      <label for=\"redTagThreshold\">Repeat Violator Red-Tag Threshold (Violations) *</label>\n");
        sb.append("      <input type=\"number\" id=\"redTagThreshold\" name=\"redTagThreshold\" min=\"1\" max=\"10\" value=\"").append(redTagThreshold).append("\" required>\n");
        sb.append("      <small style=\"color: var(--text-muted); font-size: 0.8rem;\">Patrons are automatically Red-Tagged if they hold an active overdue book or reach this many total violations.</small>\n");
        sb.append("    </div>\n");

        // Terminal Identification Section
        sb.append("    <div class=\"card-title\" style=\"padding-top: 1rem; border-top: 1px solid var(--border-light);\">&#127963;&#65039; Localized Terminal Information</div>\n");
        sb.append("    <div class=\"form-row\">\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"libraryName\">Library Display Name *</label>\n");
        sb.append("        <input type=\"text\" id=\"libraryName\" name=\"libraryName\" value=\"").append(escape(libraryName)).append("\" required>\n");
        sb.append("      </div>\n");
        sb.append("      <div class=\"form-group\">\n");
        sb.append("        <label for=\"terminalLocation\">Terminal Location *</label>\n");
        sb.append("        <input type=\"text\" id=\"terminalLocation\" name=\"terminalLocation\" value=\"").append(escape(terminalLocation)).append("\" required>\n");
        sb.append("      </div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"details-box\">\n");
        sb.append("      <div class=\"details-row\"><span class=\"details-label\">Network Host:</span><span class=\"details-val\">127.0.0.1:8080 (Strictly Offline / Localhost)</span></div>\n");
        sb.append("      <div class=\"details-row\"><span class=\"details-label\">Database Storage:</span><span>SQLite (data/library.db)</span></div>\n");
        sb.append("      <div class=\"details-row\"><span class=\"details-label\">Frontend Stack:</span><span>Pure HTML5 &amp; CSS3 (Zero Client JS)</span></div>\n");
        sb.append("    </div>\n");

        sb.append("    <div class=\"form-actions\">\n");
        sb.append("      <a href=\"/dashboard\" class=\"btn btn-secondary\">Back to Dashboard</a>\n");
        sb.append("      <button type=\"submit\" class=\"btn btn-primary\">Save Settings</button>\n");
        sb.append("    </div>\n");
        sb.append("  </form>\n");

        sb.append("  <form action=\"/settings/reset\" method=\"POST\" style=\"margin-top: 1rem; text-align: right;\">\n");
        sb.append("    <button type=\"submit\" class=\"btn btn-sm btn-secondary\">Reset to Default Settings</button>\n");
        sb.append("  </form>\n");
        sb.append("</div>\n");

        sb.append(getFooter(service));
        return sb.toString();
    }
}
