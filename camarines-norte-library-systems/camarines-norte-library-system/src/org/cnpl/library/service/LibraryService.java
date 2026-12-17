package org.cnpl.library.service;

import org.cnpl.library.db.DatabaseManager;
import org.cnpl.library.model.Book;
import org.cnpl.library.model.BorrowRecord;
import org.cnpl.library.model.LibrarianNotification;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Service Layer coordinating in-memory data structures (HashMap, ArrayList)
 * with the SQLite database persistence layer.
 * Includes Overdue Book Tracking, Violation Counter, Red Tag Indicators,
 * and Automatic Librarian Notifications (No fine payments).
 */
public class LibraryService {
    private final DatabaseManager dbManager;

    // HashMap to associate book IDs with book objects during in-memory processing (O(1) lookup)
    private final Map<Integer, Book> bookMap = new ConcurrentHashMap<>();

    //ArrayList to store lists of books and search results
    private final List<Book> bookList = new ArrayList<>();

    // In-memory cache of borrow/return transaction records
    private final List<BorrowRecord> recordList = new ArrayList<>();

    // In-memory cache of system settings (theme, loan rules, terminal info)
    private final Map<String, String> settingsMap = new ConcurrentHashMap<>();

    public LibraryService(DatabaseManager dbManager) {
        this.dbManager = dbManager;
        refreshCache();
    }

    /**
     * Refreshes in-memory collections from the SQLite database
     * and calculates real-time violation counters and red-tag indicators.
     */
    public synchronized void refreshCache() {
        // Reload settings first so thresholds apply immediately
        settingsMap.clear();
        settingsMap.putAll(dbManager.getAllSettings());

        // Run database check for overdue records first
        dbManager.updateOverdueStatuses();

        // Reload books
        List<Book> dbBooks = dbManager.getAllBooks();
        bookMap.clear();
        bookList.clear();
        for (Book b : dbBooks) {
            bookMap.put(b.getId(), b);
            bookList.add(b);
        }

        // Reload borrow records
        recordList.clear();
        recordList.addAll(dbManager.getAllBorrowRecords());

        // Calculate violation counters for all borrowers
        Map<String, Integer> violationMap = computeBorrowerViolations();
        Set<String> redTaggedSet = computeRedTaggedBorrowers(violationMap);

        // Decorate records with patron violation data
        for (BorrowRecord r : recordList) {
            String patronKey = getPatronKey(r);
            int vCount = violationMap.getOrDefault(patronKey, 0);
            boolean redTag = redTaggedSet.contains(patronKey);
            r.setBorrowerViolations(vCount);
            r.setBorrowerRedTagged(redTag);
        }
    }

    private String getPatronKey(BorrowRecord r) {
        if (r.getBorrowerIdNumber() != null && !r.getBorrowerIdNumber().trim().isEmpty()) {
            return r.getBorrowerIdNumber().trim().toUpperCase();
        }
        return r.getBorrowerName() != null ? r.getBorrowerName().trim().toUpperCase() : "";
    }

    private Map<String, Integer> computeBorrowerViolations() {
        Map<String, Integer> map = new HashMap<>();
        for (BorrowRecord r : recordList) {
            String key = getPatronKey(r);
            if (key.isEmpty()) continue;

            boolean isViolation = false;
            if (r.isCurrentlyOverdue() || "OVERDUE".equalsIgnoreCase(r.getStatus())) {
                isViolation = true;
            } else if (r.isReturnedLate()) {
                isViolation = true;
            }

            if (isViolation) {
                map.put(key, map.getOrDefault(key, 0) + 1);
            }
        }
        return map;
    }

    private Set<String> computeRedTaggedBorrowers(Map<String, Integer> violationMap) {
        Set<String> set = new HashSet<>();
        // Rule 1: Any borrower currently holding an overdue book is RED-TAGGED
        for (BorrowRecord r : recordList) {
            if (!r.isReturned() && (r.isCurrentlyOverdue() || "OVERDUE".equalsIgnoreCase(r.getStatus()))) {
                set.add(getPatronKey(r));
            }
        }
        // Rule 2: Any borrower with N or more total violations is RED-TAGGED (Repeat Offender)
        int threshold = getRedTagViolationThreshold();
        for (Map.Entry<String, Integer> entry : violationMap.entrySet()) {
            if (entry.getValue() >= threshold) {
                set.add(entry.getKey());
            }
        }
        return set;
    }

    /**
     * Returns the violation count for a given patron ID or Name
     */
    public synchronized int getBorrowerViolationCount(String borrowerIdOrName) {
        if (borrowerIdOrName == null) return 0;
        String key = borrowerIdOrName.trim().toUpperCase();
        Map<String, Integer> map = computeBorrowerViolations();
        return map.getOrDefault(key, 0);
    }

    /**
     * Checks if a borrower is currently Red-Tagged
     */
    public synchronized boolean isBorrowerRedTagged(String borrowerIdOrName) {
        if (borrowerIdOrName == null) return false;
        String key = borrowerIdOrName.trim().toUpperCase();
        Map<String, Integer> map = computeBorrowerViolations();
        Set<String> redSet = computeRedTaggedBorrowers(map);
        return redSet.contains(key);
    }

    /**
     * Returns the total count of distinct Red-Tagged borrowers in the library
     */
    public synchronized int getRedTaggedBorrowersCount() {
        Map<String, Integer> map = computeBorrowerViolations();
        return computeRedTaggedBorrowers(map).size();
    }

    /**
     * Generates automatic librarian notifications for overdue books and red-tagged patrons.
     * Can be filtered by assigned staff member or "ALL".
     */
    public synchronized List<LibrarianNotification> getAutomaticLibrarianNotifications(String staffFilter) {
        List<LibrarianNotification> notifications = new ArrayList<>();
        int notifId = 1;
        String today = LocalDate.now().toString();

        for (BorrowRecord r : recordList) {
            if (r.isReturned()) continue;

            boolean isOverdue = r.isCurrentlyOverdue() || "OVERDUE".equalsIgnoreCase(r.getStatus());
            long daysOverdue = r.getDaysOverdue();
            int violations = r.getBorrowerViolations();
            boolean redTagged = r.isBorrowerRedTagged();

            if (isOverdue) {
                String alertLevel = daysOverdue >= 4 ? "URGENT_RED_TAG" : "OVERDUE_WARNING";
                String msg = String.format("Auto-Alert: Book '%s' borrowed by %s (%s) is %d day(s) overdue (Due: %s). Action: Please issue return reminder / retrieval notice.",
                        r.getBookTitle(), r.getBorrowerName(), r.getBorrowerContact(), daysOverdue, r.getDueDate());

                LibrarianNotification notif = new LibrarianNotification(
                        notifId++,
                        r.getId(),
                        r.getAssignedStaff(),
                        r.getBookTitle(),
                        r.getBorrowerName(),
                        r.getBorrowerContact(),
                        r.getBorrowerIdNumber(),
                        (int) daysOverdue,
                        violations,
                        redTagged,
                        alertLevel,
                        today,
                        msg
                );

                if (staffFilter == null || staffFilter.isEmpty() || "ALL".equalsIgnoreCase(staffFilter) ||
                        r.getAssignedStaff().equalsIgnoreCase(staffFilter)) {
                    notifications.add(notif);
                }
            } else if (redTagged && violations >= getRedTagViolationThreshold()) {
                // Active borrower who is a repeat violator
                String msg = String.format("Caution: Active loan '%s' held by repeat violator %s (%d past violations). Monitor return closely.",
                        r.getBookTitle(), r.getBorrowerName(), violations);

                LibrarianNotification notif = new LibrarianNotification(
                        notifId++,
                        r.getId(),
                        r.getAssignedStaff(),
                        r.getBookTitle(),
                        r.getBorrowerName(),
                        r.getBorrowerContact(),
                        r.getBorrowerIdNumber(),
                        0,
                        violations,
                        true,
                        "REPEAT_VIOLATOR",
                        today,
                        msg
                );

                if (staffFilter == null || staffFilter.isEmpty() || "ALL".equalsIgnoreCase(staffFilter) ||
                        r.getAssignedStaff().equalsIgnoreCase(staffFilter)) {
                    notifications.add(notif);
                }
            }
        }

        return notifications;
    }

    /**
     * O(1) Fast lookup using HashMap
     */
    public Book getBookById(int id) {
        return bookMap.get(id);
    }

    /**
     * Returns a copy of the in-memory book list
     */
    public synchronized List<Book> getAllBooks() {
        return new ArrayList<>(bookList);
    }

    /**
     * Search books using O(n) linear search over title, author, category, ISBN, shelf
     */
    public List<Book> searchBooks(String query, String category, String availability) {
        return SearchAlgorithm.linearSearch(getAllBooks(), query, category, availability);
    }

    /**
     * Adds a new book to SQLite database and in-memory cache
     */
    public synchronized boolean addBook(Book book) {
        boolean ok = dbManager.addBook(book);
        if (ok) {
            bookMap.put(book.getId(), book);
            bookList.add(book);
        }
        return ok;
    }

    /**
     * Updates an existing book
     */
    public synchronized boolean updateBook(Book book) {
        boolean ok = dbManager.updateBook(book);
        if (ok) {
            bookMap.put(book.getId(), book);
            for (int i = 0; i < bookList.size(); i++) {
                if (bookList.get(i).getId() == book.getId()) {
                    bookList.set(i, book);
                    break;
                }
            }
        }
        return ok;
    }

    /**
     * Deletes a book
     */
    public synchronized boolean deleteBook(int id) {
        boolean ok = dbManager.deleteBook(id);
        if (ok) {
            bookMap.remove(id);
            bookList.removeIf(b -> b.getId() == id);
        }
        return ok;
    }

    /**
     * Borrow transaction
     */
    public synchronized boolean borrowBook(int bookId, String borrowerName, String borrowerType,
                                           String contact, String idNumber, String borrowDate,
                                           String dueDate, String assignedStaff) {
        Book book = bookMap.get(bookId);
        if (book == null || !book.isAvailable()) {
            return false;
        }

        if (borrowDate == null || borrowDate.trim().isEmpty()) {
            borrowDate = LocalDate.now().toString();
        }
        if (dueDate == null || dueDate.trim().isEmpty()) {
            dueDate = LocalDate.now().plusDays(getDefaultLoanDays()).toString();
        }

        BorrowRecord record = new BorrowRecord(
                0,
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                borrowerName,
                borrowerType,
                contact,
                idNumber,
                borrowDate,
                dueDate,
                null,
                assignedStaff,
                "BORROWED"
        );

        boolean ok = dbManager.addBorrowRecord(record);
        if (ok) {
            book.borrowCopy();
            refreshCache();
            return true;
        }
        return false;
    }

    /**
     * Return transaction
     */
    public synchronized boolean returnBook(int recordId, String returnDate) {
        if (returnDate == null || returnDate.trim().isEmpty()) {
            returnDate = LocalDate.now().toString();
        }
        boolean ok = dbManager.returnBook(recordId, returnDate);
        if (ok) {
            refreshCache();
            return true;
        }
        return false;
    }

    // --- Records and History ---

    public synchronized List<BorrowRecord> getAllRecords(String statusFilter) {
        if (statusFilter == null || statusFilter.isEmpty() || "ALL".equalsIgnoreCase(statusFilter)) {
            return new ArrayList<>(recordList);
        }
        return recordList.stream()
                .filter(r -> statusFilter.equalsIgnoreCase(r.getStatus()))
                .collect(Collectors.toList());
    }

    /**
     * Get recent borrowed records (sorted newest first)
     */
    public synchronized List<BorrowRecord> getRecentBorrowed(int limit) {
        return recordList.stream()
                .filter(r -> "BORROWED".equalsIgnoreCase(r.getStatus()) || "OVERDUE".equalsIgnoreCase(r.getStatus()))
                .sorted((a, b) -> Integer.compare(b.getId(), a.getId()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Get recent returned records
     */
    public synchronized List<BorrowRecord> getRecentReturned(int limit) {
        return recordList.stream()
                .filter(BorrowRecord::isReturned)
                .sorted((a, b) -> Integer.compare(b.getId(), a.getId()))
                .limit(limit)
                .collect(Collectors.toList());
    }

    /**
     * Overdue records using O(n) scan
     */
    public synchronized List<BorrowRecord> getOverdueRecords() {
        return SearchAlgorithm.findOverdueRecords(recordList);
    }

    /**
     * Due soon records (next 3 days)
     */
    public synchronized List<BorrowRecord> getDueSoonRecords(int days) {
        return SearchAlgorithm.findDueSoonRecords(recordList, days);
    }

    // --- Statistics & Metrics ---

    public synchronized int getTotalTitlesCount() {
        return bookList.size();
    }

    public synchronized int getTotalCopiesCount() {
        int count = 0;
        for (Book b : bookList) {
            count += b.getTotalCopies();
        }
        return count;
    }

    public synchronized int getAvailableCopiesCount() {
        int count = 0;
        for (Book b : bookList) {
            count += b.getAvailableCopies();
        }
        return count;
    }

    public synchronized int getActiveBorrowedCount() {
        int count = 0;
        for (BorrowRecord r : recordList) {
            if (!r.isReturned()) {
                count++;
            }
        }
        return count;
    }

    public synchronized int getOverdueCount() {
        return getOverdueRecords().size();
    }

    public synchronized List<String> getAllCategories() {
        Set<String> set = new TreeSet<>();
        for (Book b : bookList) {
            if (b.getCategory() != null && !b.getCategory().trim().isEmpty()) {
                set.add(b.getCategory().trim());
            }
        }
        return new ArrayList<>(set);
    }

    public List<String> getStaffList() {
        return Arrays.asList(
                "Princess Cassandra P. Totanes (Chief Librarian)",
                "Karl Lawrence F. Relevo (Assistant Librarian)",
                "Lorraine Zoe C. Castillo (Cataloging Staff)",
                "Shan Zaki Laxina (Circulation Staff)",
                "Kian Earl Jalimao (Data Administrator)",
                "Aries Bianca M. Mago (Reader Services)"
        );
    }

    // --- System Settings Operations ---

    public synchronized String getTheme() {
        String theme = settingsMap.getOrDefault("theme", "light");
        return "dark".equalsIgnoreCase(theme) ? "dark" : "light";
    }

    public synchronized boolean isDarkMode() {
        return "dark".equalsIgnoreCase(getTheme());
    }

    public synchronized boolean setTheme(String theme) {
        String cleanTheme = "dark".equalsIgnoreCase(theme) ? "dark" : "light";
        boolean ok = dbManager.saveSetting("theme", cleanTheme);
        if (ok) {
            settingsMap.put("theme", cleanTheme);
        }
        return ok;
    }

    public synchronized int getDefaultLoanDays() {
        return parseIntSetting("default_loan_days", 7, 1, 60);
    }

    public synchronized int getDueSoonDays() {
        return parseIntSetting("due_soon_days", 3, 1, 14);
    }

    public synchronized int getRedTagViolationThreshold() {
        return parseIntSetting("red_tag_violation_threshold", 2, 1, 10);
    }

    public synchronized String getLibraryName() {
        String val = settingsMap.get("library_name");
        return (val != null && !val.trim().isEmpty()) ? val.trim() : "Camarines Norte Provincial Library";
    }

    public synchronized String getTerminalLocation() {
        String val = settingsMap.get("terminal_location");
        return (val != null && !val.trim().isEmpty()) ? val.trim() : "Provincial Capitol Compound, Daet";
    }

    public synchronized boolean updateSettings(String theme, int defaultLoanDays, int dueSoonDays,
                                               int redTagThreshold, String libraryName, String terminalLocation) {
        String cleanTheme = "dark".equalsIgnoreCase(theme) ? "dark" : "light";
        int cleanLoan = Math.max(1, Math.min(60, defaultLoanDays));
        int cleanDueSoon = Math.max(1, Math.min(14, dueSoonDays));
        int cleanThreshold = Math.max(1, Math.min(10, redTagThreshold));
        String cleanName = (libraryName != null && !libraryName.trim().isEmpty())
                ? libraryName.trim() : "Camarines Norte Provincial Library";
        String cleanLoc = (terminalLocation != null && !terminalLocation.trim().isEmpty())
                ? terminalLocation.trim() : "Provincial Capitol Compound, Daet";

        Map<String, String> updates = new LinkedHashMap<>();
        updates.put("theme", cleanTheme);
        updates.put("default_loan_days", String.valueOf(cleanLoan));
        updates.put("due_soon_days", String.valueOf(cleanDueSoon));
        updates.put("red_tag_violation_threshold", String.valueOf(cleanThreshold));
        updates.put("library_name", cleanName);
        updates.put("terminal_location", cleanLoc);

        boolean ok = dbManager.saveSettings(updates);
        if (ok) {
            refreshCache();
        }
        return ok;
    }

    public synchronized boolean resetSettings() {
        boolean ok = dbManager.resetDefaultSettings();
        if (ok) {
            refreshCache();
        }
        return ok;
    }

    private int parseIntSetting(String key, int fallback, int min, int max) {
        try {
            String raw = settingsMap.get(key);
            if (raw != null) {
                int parsed = Integer.parseInt(raw.trim());
                return Math.max(min, Math.min(max, parsed));
            }
        } catch (Exception ignored) {}
        return fallback;
    }
}
