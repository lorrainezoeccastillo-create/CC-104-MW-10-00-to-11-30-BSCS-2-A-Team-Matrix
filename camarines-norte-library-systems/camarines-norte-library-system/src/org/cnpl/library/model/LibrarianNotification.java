package org.cnpl.library.model;

/**
 * Represents an automatic notification dispatched to librarians
 * for overdue books, repeat violations, and red-tagged patrons.
 */
public class LibrarianNotification {
    private int id;
    private int recordId;
    private String staffName;
    private String bookTitle;
    private String borrowerName;
    private String borrowerContact;
    private String borrowerIdNumber;
    private int daysOverdue;
    private int violationCount;
    private boolean isRedTagged;
    private String alertLevel; // URGENT_RED_TAG, OVERDUE_WARNING, REPEAT_VIOLATOR
    private String generatedAt;
    private String message;

    public LibrarianNotification() {}

    public LibrarianNotification(int id, int recordId, String staffName, String bookTitle,
                                 String borrowerName, String borrowerContact, String borrowerIdNumber,
                                 int daysOverdue, int violationCount, boolean isRedTagged,
                                 String alertLevel, String generatedAt, String message) {
        this.id = id;
        this.recordId = recordId;
        this.staffName = staffName;
        this.bookTitle = bookTitle;
        this.borrowerName = borrowerName;
        this.borrowerContact = borrowerContact;
        this.borrowerIdNumber = borrowerIdNumber;
        this.daysOverdue = daysOverdue;
        this.violationCount = violationCount;
        this.isRedTagged = isRedTagged;
        this.alertLevel = alertLevel;
        this.generatedAt = generatedAt;
        this.message = message;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getRecordId() { return recordId; }
    public void setRecordId(int recordId) { this.recordId = recordId; }

    public String getStaffName() { return staffName; }
    public void setStaffName(String staffName) { this.staffName = staffName; }

    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    public String getBorrowerName() { return borrowerName; }
    public void setBorrowerName(String borrowerName) { this.borrowerName = borrowerName; }

    public String getBorrowerContact() { return borrowerContact; }
    public void setBorrowerContact(String borrowerContact) { this.borrowerContact = borrowerContact; }

    public String getBorrowerIdNumber() { return borrowerIdNumber; }
    public void setBorrowerIdNumber(String borrowerIdNumber) { this.borrowerIdNumber = borrowerIdNumber; }

    public int getDaysOverdue() { return daysOverdue; }
    public void setDaysOverdue(int daysOverdue) { this.daysOverdue = daysOverdue; }

    public int getViolationCount() { return violationCount; }
    public void setViolationCount(int violationCount) { this.violationCount = violationCount; }

    public boolean isRedTagged() { return isRedTagged; }
    public void setRedTagged(boolean redTagged) { isRedTagged = redTagged; }

    public String getAlertLevel() { return alertLevel; }
    public void setAlertLevel(String alertLevel) { this.alertLevel = alertLevel; }

    public String getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(String generatedAt) { this.generatedAt = generatedAt; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
