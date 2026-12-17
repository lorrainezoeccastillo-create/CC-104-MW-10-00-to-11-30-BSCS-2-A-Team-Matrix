package org.cnpl.library.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Represents a Borrow and Return transaction in the Camarines Norte Provincial Library System.
 * Enhanced with overdue tracking, violation counter, and red-tag indicators.
 * (No monetary fine transaction/payment involved).
 */
public class BorrowRecord {
    private int id;
    private int bookId;
    private String bookTitle;
    private String bookAuthor;
    private String borrowerName;
    private String borrowerType; // Student, Teacher, Researcher, Staff, Citizen
    private String borrowerContact;
    private String borrowerIdNumber;
    private String borrowDate;   // YYYY-MM-DD
    private String dueDate;      // YYYY-MM-DD
    private String returnDate;   // YYYY-MM-DD or null
    private String assignedStaff;// Name of Librarian/Staff who issued or received
    private String status;       // BORROWED, RETURNED, OVERDUE

    // Enhanced tracking attributes
    private int borrowerViolations = 0;
    private boolean borrowerRedTagged = false;

    public BorrowRecord() {}

    public BorrowRecord(int id, int bookId, String bookTitle, String bookAuthor,
                        String borrowerName, String borrowerType, String borrowerContact,
                        String borrowerIdNumber, String borrowDate, String dueDate,
                        String returnDate, String assignedStaff, String status) {
        this.id = id;
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.bookAuthor = bookAuthor;
        this.borrowerName = borrowerName;
        this.borrowerType = borrowerType;
        this.borrowerContact = borrowerContact;
        this.borrowerIdNumber = borrowerIdNumber;
        this.borrowDate = borrowDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
        this.assignedStaff = assignedStaff;
        this.status = status;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }

    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    public String getBookAuthor() { return bookAuthor; }
    public void setBookAuthor(String bookAuthor) { this.bookAuthor = bookAuthor; }

    public String getBorrowerName() { return borrowerName; }
    public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }

    public String getBorrowerType() { return borrowerType; }
    public void setBorrowerType(String borrowerType) { this.borrowerType = borrowerType; }

    public String getBorrowerContact() { return borrowerContact; }
    public void setBorrowerContact(String borrowerContact) { this.borrowerContact = borrowerContact; }

    public String getBorrowerIdNumber() { return borrowerIdNumber; }
    public void setBorrowerIdNumber(String borrowerIdNumber) { this.borrowerIdNumber = borrowerIdNumber; }

    public String getBorrowDate() { return borrowDate; }
    public void setBorrowDate(String borrowDate) { this.borrowDate = borrowDate; }

    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }

    public String getReturnDate() { return returnDate; }
    public void setReturnDate(String returnDate) { this.returnDate = returnDate; }

    public String getAssignedStaff() { return assignedStaff; }
    public void setAssignedStaff(String assignedStaff) { this.assignedStaff = assignedStaff; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getBorrowerViolations() { return borrowerViolations; }
    public void setBorrowerViolations(int borrowerViolations) { this.borrowerViolations = borrowerViolations; }

    public boolean isBorrowerRedTagged() { return borrowerRedTagged; }
    public void setBorrowerRedTagged(boolean borrowerRedTagged) { this.borrowerRedTagged = borrowerRedTagged; }

    public boolean isReturned() {
        return "RETURNED".equalsIgnoreCase(status) || (returnDate != null && !returnDate.trim().isEmpty());
    }

    /**
     * Checks if this record is currently overdue based on the current date.
     */
    public boolean isCurrentlyOverdue() {
        if (isReturned()) {
            return false;
        }
        try {
            LocalDate due = LocalDate.parse(dueDate);
            return LocalDate.now().isAfter(due);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Checks if the book was returned late (after its due date).
     */
    public boolean isReturnedLate() {
        if (!isReturned() || returnDate == null || returnDate.trim().isEmpty()) {
            return false;
        }
        try {
            LocalDate due = LocalDate.parse(dueDate);
            LocalDate ret = LocalDate.parse(returnDate);
            return ret.isAfter(due);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Calculates the number of days overdue. Returns 0 if not overdue.
     */
    public long getDaysOverdue() {
        if (isReturned()) {
            if (isReturnedLate()) {
                try {
                    LocalDate due = LocalDate.parse(dueDate);
                    LocalDate ret = LocalDate.parse(returnDate);
                    return ChronoUnit.DAYS.between(due, ret);
                } catch (Exception ignored) {}
            }
            return 0;
        }
        try {
            LocalDate due = LocalDate.parse(dueDate);
            LocalDate today = LocalDate.now();
            if (today.isAfter(due)) {
                return ChronoUnit.DAYS.between(due, today);
            }
        } catch (Exception ignored) {}
        return 0;
    }

    /**
     * Calculates days until due. Negative if overdue.
     */
    public long getDaysRemaining() {
        try {
            LocalDate due = LocalDate.parse(dueDate);
            LocalDate today = LocalDate.now();
            return ChronoUnit.DAYS.between(today, due);
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Returns overdue severity level for visual badging.
     */
    public String getOverdueSeverity() {
        long days = getDaysOverdue();
        if (days >= 4) return "CRITICAL";
        if (days >= 1) return "WARNING";
        return "NORMAL";
    }
}
