package org.cnpl.library.service;

import org.cnpl.library.model.Book;
import org.cnpl.library.model.BorrowRecord;

import java.time.LocalDate;
import java.util.*;

/**
 * Implementation of algorithms highlighted in Slide 10 & Slide 12:
 * - Linear Search: O(n) scan through unsorted book collections by keyword
 * - Binary Search: O(log n) search on sorted book lists by ID or Title
 * - Overdue Monitoring: O(n) checking of active borrowing records
 */
public class SearchAlgorithm {

    /**
     * Linear Search - O(n): Checks title, author, category, ISBN, and shelf location
     */
    public static List<Book> linearSearch(List<Book> books, String query, String categoryFilter, String availabilityFilter) {
        List<Book> results = new ArrayList<>();
        if (books == null) return results;

        String q = (query == null) ? "" : query.trim().toLowerCase();
        boolean hasQuery = !q.isEmpty();

        for (Book book : books) {
            boolean matchesQuery = true;
            if (hasQuery) {
                matchesQuery = (book.getTitle() != null && book.getTitle().toLowerCase().contains(q)) ||
                               (book.getAuthor() != null && book.getAuthor().toLowerCase().contains(q)) ||
                               (book.getCategory() != null && book.getCategory().toLowerCase().contains(q)) ||
                               (book.getIsbn() != null && book.getIsbn().toLowerCase().contains(q)) ||
                               (book.getShelfLocation() != null && book.getShelfLocation().toLowerCase().contains(q));
            }

            boolean matchesCategory = true;
            if (categoryFilter != null && !categoryFilter.isEmpty() && !"ALL".equalsIgnoreCase(categoryFilter)) {
                matchesCategory = categoryFilter.equalsIgnoreCase(book.getCategory());
            }

            boolean matchesAvailability = true;
            if (availabilityFilter != null && !availabilityFilter.isEmpty() && !"ALL".equalsIgnoreCase(availabilityFilter)) {
                if ("AVAILABLE".equalsIgnoreCase(availabilityFilter)) {
                    matchesAvailability = book.isAvailable();
                } else if ("BORROWED".equalsIgnoreCase(availabilityFilter)) {
                    matchesAvailability = !book.isAvailable() || book.getAvailableCopies() < book.getTotalCopies();
                }
            }

            if (matchesQuery && matchesCategory && matchesAvailability) {
                results.add(book);
            }
        }
        return results;
    }

    /**
     * Binary Search - O(log n): Finds a book by ID in a pre-sorted list of books.
     */
    public static Book binarySearchById(List<Book> sortedBooks, int targetId) {
        if (sortedBooks == null || sortedBooks.isEmpty()) return null;

        int low = 0;
        int high = sortedBooks.size() - 1;

        while (low <= high) {
            int mid = low + (high - low) / 2;
            Book midBook = sortedBooks.get(mid);
            if (midBook.getId() == targetId) {
                return midBook;
            }
            if (midBook.getId() < targetId) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return null;
    }

    /**
     * Overdue Book Monitoring - O(n): Scans active borrowing records to identify overdue items.
     */
    public static List<BorrowRecord> findOverdueRecords(List<BorrowRecord> records) {
        List<BorrowRecord> overdueList = new ArrayList<>();
        if (records == null) return overdueList;

        LocalDate today = LocalDate.now();
        for (BorrowRecord r : records) {
            if (!r.isReturned()) {
                try {
                    LocalDate dueDate = LocalDate.parse(r.getDueDate());
                    if (today.isAfter(dueDate)) {
                        overdueList.add(r);
                    }
                } catch (Exception ignored) {}
            }
        }
        return overdueList;
    }

    /**
     * Due Soon Monitoring - O(n): Scans active records due within next 'daysThreshold' days.
     */
    public static List<BorrowRecord> findDueSoonRecords(List<BorrowRecord> records, int daysThreshold) {
        List<BorrowRecord> dueSoonList = new ArrayList<>();
        if (records == null) return dueSoonList;

        LocalDate today = LocalDate.now();
        LocalDate threshold = today.plusDays(daysThreshold);

        for (BorrowRecord r : records) {
            if (!r.isReturned()) {
                try {
                    LocalDate dueDate = LocalDate.parse(r.getDueDate());
                    if (!dueDate.isBefore(today) && !dueDate.isAfter(threshold)) {
                        dueSoonList.add(r);
                    }
                } catch (Exception ignored) {}
            }
        }
        return dueSoonList;
    }
}
