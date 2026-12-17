package org.cnpl.library.db;

import org.cnpl.library.model.Book;
import org.cnpl.library.model.BorrowRecord;

import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Handles SQLite database connections, schema migrations, and queries
 * for the Camarines Norte Provincial Library Overhauled System.
 */
public class DatabaseManager {
    private static final String DB_DIR = "data";
    private static final String DB_FILE = "data/library.db";
    private static final String DB_URL = "jdbc:sqlite:" + DB_FILE;

    public DatabaseManager() {
        initDatabase();
    }

    private void initDatabase() {
        try {
            File dir = new File(DB_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // Register SQLite JDBC driver
            Class.forName("org.sqlite.JDBC");

            try (Connection conn = getConnection()) {
                createTables(conn);
                seedInitialDataIfEmpty(conn);
                seedDefaultSettings(conn);
            }
        } catch (Exception e) {
            System.err.println("[DatabaseManager] Error initializing SQLite database: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(DB_URL);
    }

    private void createTables(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            // Books table
            stmt.execute("CREATE TABLE IF NOT EXISTS books (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "isbn TEXT UNIQUE, " +
                    "title TEXT NOT NULL, " +
                    "author TEXT NOT NULL, " +
                    "category TEXT NOT NULL, " +
                    "publisher TEXT, " +
                    "publication_year INTEGER, " +
                    "shelf_location TEXT, " +
                    "total_copies INTEGER NOT NULL, " +
                    "available_copies INTEGER NOT NULL" +
                    ");");

            // Borrow records table
            stmt.execute("CREATE TABLE IF NOT EXISTS borrow_records (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "book_id INTEGER NOT NULL, " +
                    "book_title TEXT NOT NULL, " +
                    "book_author TEXT, " +
                    "borrower_name TEXT NOT NULL, " +
                    "borrower_type TEXT NOT NULL, " +
                    "borrower_contact TEXT, " +
                    "borrower_id_number TEXT, " +
                    "borrow_date TEXT NOT NULL, " +
                    "due_date TEXT NOT NULL, " +
                    "return_date TEXT, " +
                    "assigned_staff TEXT NOT NULL, " +
                    "status TEXT NOT NULL, " +
                    "FOREIGN KEY(book_id) REFERENCES books(id)" +
                    ");");

            // Users table (staff & patrons)
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "username TEXT UNIQUE, " +
                    "full_name TEXT NOT NULL, " +
                    "role TEXT NOT NULL, " +
                    "id_number TEXT, " +
                    "email_contact TEXT" +
                    ");");

            // Settings table (theme, loan rules, terminal info)
            stmt.execute("CREATE TABLE IF NOT EXISTS settings (" +
                    "setting_key TEXT PRIMARY KEY, " +
                    "setting_value TEXT NOT NULL" +
                    ");");

            // Create index for fast searching as highlighted in Slide 9 & 12
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_books_title ON books(title);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_books_author ON books(author);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_records_status ON borrow_records(status);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_records_due ON borrow_records(due_date);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_records_patron ON borrow_records(borrower_id_number);");
        }
    }

    private void seedInitialDataIfEmpty(Connection conn) throws SQLException {
        // Check if books table is empty
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) AS count FROM books")) {
            if (rs.next() && rs.getInt("count") == 0) {
                System.out.println("[DatabaseManager] Seeding initial library catalog for Camarines Norte Provincial Library...");

                // Insert Books
                String bookInsert = "INSERT INTO books (isbn, title, author, category, publisher, publication_year, shelf_location, total_copies, available_copies) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(bookInsert)) {
                    Object[][] initialBooks = {
                            {"CNPL-HIS-001", "History of Camarines Norte: Land of Gold and Heroes", "Dr. Ramon B. Imperial", "Local History", "Camarines Norte Heritage Council", 2018, "Filipiniana Sec. F-1", 5, 4},
                            {"CNPL-LIT-002", "Noli Me Tangere (Centennial Edition)", "Dr. Jose Rizal", "Literature", "National Historical Institute", 2011, "General Lit Sec. L-3", 8, 7},
                            {"CNPL-LIT-003", "El Filibusterismo", "Dr. Jose Rizal", "Literature", "National Historical Institute", 2012, "General Lit Sec. L-3", 6, 5},
                            {"CNPL-HIS-004", "The Philippine Revolution in the Bicol Region", "Elias M. Ataviado", "History", "Bicol Historical Society", 2005, "Filipiniana Sec. F-2", 4, 3},
                            {"CNPL-FOL-005", "Bicolano Folktales and Regional Legends of Daet", "Ma. Corazon Ortiz", "Cultural Studies", "Bicol University Press", 2019, "Filipiniana Sec. F-1", 4, 4},
                            {"CNPL-CS-006", "Introduction to Algorithms (4th Edition)", "Thomas H. Cormen, Charles E. Leiserson", "Computer Science", "MIT Press", 2022, "Tech & Sciences Sec. T-2", 5, 4},
                            {"CNPL-CS-007", "Data Structures and Algorithms in Java", "Robert Lafore", "Computer Science", "Sams Publishing", 2017, "Tech & Sciences Sec. T-2", 4, 4},
                            {"CNPL-LAW-008", "The Local Government Code of 1991 (Annotated)", "Jose N. Nolledo", "Law & Governance", "Rex Bookstore", 2020, "Law Reference Sec. R-4", 3, 1},
                            {"CNPL-SCI-009", "Philippine Marine Biodiversity & Pacific Coastal Ecosystems", "Dr. Angel Alcala", "Natural Science", "UP Press", 2016, "Science Sec. S-1", 4, 3},
                            {"CNPL-LIT-010", "Florante at Laura (Salin at Paliwanag)", "Francisco Balagtas", "Filipiniana", "Anvil Publishing", 2015, "General Lit Sec. L-2", 7, 7}
                    };

                    for (Object[] b : initialBooks) {
                        ps.setString(1, (String) b[0]);
                        ps.setString(2, (String) b[1]);
                        ps.setString(3, (String) b[2]);
                        ps.setString(4, (String) b[3]);
                        ps.setString(5, (String) b[4]);
                        ps.setInt(6, (Integer) b[5]);
                        ps.setString(7, (String) b[6]);
                        ps.setInt(8, (Integer) b[7]);
                        ps.setInt(9, (Integer) b[8]);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                // Insert Staff Members
                String userInsert = "INSERT INTO users (username, full_name, role, id_number, email_contact) VALUES (?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(userInsert)) {
                    Object[][] staffList = {
                            {"ptotanes", "Princess Cassandra P. Totanes (Chief Librarian)", "LIBRARIAN", "STAFF-2026-001", "ptotanes@camarinesnorte.gov.ph"},
                            {"krelevo", "Karl Lawrence F. Relevo (Assistant Librarian)", "STAFF", "STAFF-2026-002", "krelevo@camarinesnorte.gov.ph"},
                            {"lcastillo", "Lorraine Zoe C. Castillo (Cataloging Staff)", "STAFF", "STAFF-2026-003", "lcastillo@camarinesnorte.gov.ph"},
                            {"slaxina", "Shan Zaki Laxina (Circulation Staff)", "STAFF", "STAFF-2026-004", "slaxina@camarinesnorte.gov.ph"}
                    };
                    for (Object[] u : staffList) {
                        ps.setString(1, (String) u[0]);
                        ps.setString(2, (String) u[1]);
                        ps.setString(3, (String) u[2]);
                        ps.setString(4, (String) u[3]);
                        ps.setString(5, (String) u[4]);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                // Insert Seed Transactions
                LocalDate today = LocalDate.now();
                String recordInsert = "INSERT INTO borrow_records (book_id, book_title, book_author, borrower_name, borrower_type, borrower_contact, borrower_id_number, borrow_date, due_date, return_date, assigned_staff, status) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(recordInsert)) {
                    // 1. Returned on time (Clean record)
                    ps.setInt(1, 2);
                    ps.setString(2, "Noli Me Tangere (Centennial Edition)");
                    ps.setString(3, "Dr. Jose Rizal");
                    ps.setString(4, "Maria Clara De Los Santos");
                    ps.setString(5, "Student");
                    ps.setString(6, "0917-123-4567");
                    ps.setString(7, "STU-2026-8910");
                    ps.setString(8, today.minusDays(14).toString());
                    ps.setString(9, today.minusDays(7).toString());
                    ps.setString(10, today.minusDays(8).toString());
                    ps.setString(11, "Princess Cassandra P. Totanes (Chief Librarian)");
                    ps.setString(12, "RETURNED");
                    ps.addBatch();

                    // 2. Active borrowed book (Due in 3 days)
                    ps.setInt(1, 1);
                    ps.setString(2, "History of Camarines Norte: Land of Gold and Heroes");
                    ps.setString(3, "Dr. Ramon B. Imperial");
                    ps.setString(4, "Prof. Bernardo Carpio");
                    ps.setString(5, "Teacher");
                    ps.setString(6, "0920-555-8821");
                    ps.setString(7, "TEA-2026-3021");
                    ps.setString(8, today.minusDays(4).toString());
                    ps.setString(9, today.plusDays(3).toString());
                    ps.setString(10, null);
                    ps.setString(11, "Karl Lawrence F. Relevo (Assistant Librarian)");
                    ps.setString(12, "BORROWED");
                    ps.addBatch();

                    // 3. Overdue book (Due 4 days ago) -> Triggers Red Tag & Librarian Notification!
                    ps.setInt(1, 8);
                    ps.setString(2, "The Local Government Code of 1991 (Annotated)");
                    ps.setString(3, "Jose N. Nolledo");
                    ps.setString(4, "Atty. Juanito Vinzons");
                    ps.setString(5, "Researcher");
                    ps.setString(6, "0919-444-9988");
                    ps.setString(7, "RES-2026-1102");
                    ps.setString(8, today.minusDays(11).toString());
                    ps.setString(9, today.minusDays(4).toString());
                    ps.setString(10, null);
                    ps.setString(11, "Lorraine Zoe C. Castillo (Cataloging Staff)");
                    ps.setString(12, "OVERDUE");
                    ps.addBatch();

                    // 4. Past record of Atty. Juanito Vinzons returned 5 days late (Counts as violation #2 -> Repeat Violator)
                    ps.setInt(1, 9);
                    ps.setString(2, "Philippine Marine Biodiversity & Pacific Coastal Ecosystems");
                    ps.setString(3, "Dr. Angel Alcala");
                    ps.setString(4, "Atty. Juanito Vinzons");
                    ps.setString(5, "Researcher");
                    ps.setString(6, "0919-444-9988");
                    ps.setString(7, "RES-2026-1102");
                    ps.setString(8, today.minusDays(30).toString());
                    ps.setString(9, today.minusDays(23).toString());
                    ps.setString(10, today.minusDays(18).toString()); // returned 5 days late!
                    ps.setString(11, "Princess Cassandra P. Totanes (Chief Librarian)");
                    ps.setString(12, "RETURNED");
                    ps.addBatch();

                    // 5. Active borrowed book (Due tomorrow)
                    ps.setInt(1, 6);
                    ps.setString(2, "Introduction to Algorithms (4th Edition)");
                    ps.setString(3, "Thomas H. Cormen, Charles E. Leiserson");
                    ps.setString(4, "Danilo Magtanggol");
                    ps.setString(5, "Student");
                    ps.setString(6, "0928-777-1234");
                    ps.setString(7, "STU-2026-4421");
                    ps.setString(8, today.minusDays(6).toString());
                    ps.setString(9, today.plusDays(1).toString());
                    ps.setString(10, null);
                    ps.setString(11, "Shan Zaki Laxina (Circulation Staff)");
                    ps.setString(12, "BORROWED");
                    ps.addBatch();

                    // 6. Another Overdue Book (Due 2 days ago) -> Assigned to Princess Totanes
                    ps.setInt(1, 9);
                    ps.setString(2, "Philippine Marine Biodiversity & Pacific Coastal Ecosystems");
                    ps.setString(3, "Dr. Angel Alcala");
                    ps.setString(4, "Rodrigo Alcala");
                    ps.setString(5, "Student");
                    ps.setString(6, "0918-999-5511");
                    ps.setString(7, "STU-2026-7733");
                    ps.setString(8, today.minusDays(9).toString());
                    ps.setString(9, today.minusDays(2).toString());
                    ps.setString(10, null);
                    ps.setString(11, "Princess Cassandra P. Totanes (Chief Librarian)");
                    ps.setString(12, "OVERDUE");
                    ps.addBatch();

                    ps.executeBatch();
                }
                System.out.println("[DatabaseManager] Database initialized with enhanced seed records.");
            }
        }
    }

    private void seedDefaultSettings(Connection conn) throws SQLException {
        String sql = "INSERT OR IGNORE INTO settings (setting_key, setting_value) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            String[][] defaults = {
                    {"theme", "light"},
                    {"default_loan_days", "7"},
                    {"due_soon_days", "3"},
                    {"red_tag_violation_threshold", "2"},
                    {"library_name", "Camarines Norte Provincial Library"},
                    {"terminal_location", "Provincial Capitol Compound, Daet"}
            };
            for (String[] entry : defaults) {
                ps.setString(1, entry[0]);
                ps.setString(2, entry[1]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // --- Settings Operations ---

    public Map<String, String> getAllSettings() {
        Map<String, String> map = new HashMap<>();
        String sql = "SELECT setting_key, setting_value FROM settings";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getString("setting_key"), rs.getString("setting_value"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return map;
    }

    public boolean saveSetting(String key, String value) {
        String sql = "INSERT INTO settings (setting_key, setting_value) VALUES (?, ?) " +
                "ON CONFLICT(setting_key) DO UPDATE SET setting_value = excluded.setting_value";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean saveSettings(Map<String, String> values) {
        String sql = "INSERT INTO settings (setting_key, setting_value) VALUES (?, ?) " +
                "ON CONFLICT(setting_key) DO UPDATE SET setting_value = excluded.setting_value";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Map.Entry<String, String> entry : values.entrySet()) {
                ps.setString(1, entry.getKey());
                ps.setString(2, entry.getValue());
                ps.addBatch();
            }
            ps.executeBatch();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean resetDefaultSettings() {
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put("theme", "light");
        defaults.put("default_loan_days", "7");
        defaults.put("due_soon_days", "3");
        defaults.put("red_tag_violation_threshold", "2");
        defaults.put("library_name", "Camarines Norte Provincial Library");
        defaults.put("terminal_location", "Provincial Capitol Compound, Daet");
        return saveSettings(defaults);
    }

    // --- Book Operations ---

    public List<Book> getAllBooks() {
        List<Book> list = new ArrayList<>();
        String sql = "SELECT * FROM books ORDER BY id ASC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapBook(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public Book getBookById(int id) {
        String sql = "SELECT * FROM books WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapBook(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean addBook(Book book) {
        String sql = "INSERT INTO books (isbn, title, author, category, publisher, publication_year, shelf_location, total_copies, available_copies) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            ps.setString(3, book.getAuthor());
            ps.setString(4, book.getCategory());
            ps.setString(5, book.getPublisher());
            ps.setInt(6, book.getPublicationYear());
            ps.setString(7, book.getShelfLocation());
            ps.setInt(8, book.getTotalCopies());
            ps.setInt(9, book.getAvailableCopies());
            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        book.setId(keys.getInt(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean updateBook(Book book) {
        String sql = "UPDATE books SET isbn=?, title=?, author=?, category=?, publisher=?, publication_year=?, shelf_location=?, total_copies=?, available_copies=? WHERE id=?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, book.getIsbn());
            ps.setString(2, book.getTitle());
            ps.setString(3, book.getAuthor());
            ps.setString(4, book.getCategory());
            ps.setString(5, book.getPublisher());
            ps.setInt(6, book.getPublicationYear());
            ps.setString(7, book.getShelfLocation());
            ps.setInt(8, book.getTotalCopies());
            ps.setInt(9, book.getAvailableCopies());
            ps.setInt(10, book.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean deleteBook(int id) {
        String sql = "DELETE FROM books WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public void updateAvailableCopies(int bookId, int delta) {
        String sql = "UPDATE books SET available_copies = available_copies + ? WHERE id = ? AND available_copies + ? >= 0 AND available_copies + ? <= total_copies";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, delta);
            ps.setInt(2, bookId);
            ps.setInt(3, delta);
            ps.setInt(4, delta);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // --- Borrow / Return Record Operations ---

    public List<BorrowRecord> getAllBorrowRecords() {
        List<BorrowRecord> list = new ArrayList<>();
        String sql = "SELECT * FROM borrow_records ORDER BY id DESC";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(mapBorrowRecord(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean addBorrowRecord(BorrowRecord record) {
        String sql = "INSERT INTO borrow_records (book_id, book_title, book_author, borrower_name, borrower_type, borrower_contact, borrower_id_number, borrow_date, due_date, return_date, assigned_staff, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, record.getBookId());
            ps.setString(2, record.getBookTitle());
            ps.setString(3, record.getBookAuthor());
            ps.setString(4, record.getBorrowerName());
            ps.setString(5, record.getBorrowerType());
            ps.setString(6, record.getBorrowerContact());
            ps.setString(7, record.getBorrowerIdNumber());
            ps.setString(8, record.getBorrowDate());
            ps.setString(9, record.getDueDate());
            ps.setString(10, record.getReturnDate());
            ps.setString(11, record.getAssignedStaff());
            ps.setString(12, record.getStatus());

            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        record.setId(keys.getInt(1));
                    }
                }
                // Decrement book availability in database
                updateAvailableCopies(record.getBookId(), -1);
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean returnBook(int recordId, String returnDate) {
        String selectSql = "SELECT book_id, status FROM borrow_records WHERE id = ?";
        int bookId = -1;
        String currentStatus = "";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setInt(1, recordId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    bookId = rs.getInt("book_id");
                    currentStatus = rs.getString("status");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }

        if (bookId == -1 || "RETURNED".equalsIgnoreCase(currentStatus)) {
            return false;
        }

        String updateSql = "UPDATE borrow_records SET return_date = ?, status = 'RETURNED' WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(updateSql)) {
            ps.setString(1, returnDate);
            ps.setInt(2, recordId);
            int affected = ps.executeUpdate();
            if (affected > 0) {
                updateAvailableCopies(bookId, +1);
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public void updateOverdueStatuses() {
        LocalDate today = LocalDate.now();
        String sql = "UPDATE borrow_records SET status = 'OVERDUE' WHERE status = 'BORROWED' AND due_date < ? AND return_date IS NULL";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, today.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private Book mapBook(ResultSet rs) throws SQLException {
        return new Book(
                rs.getInt("id"),
                rs.getString("isbn"),
                rs.getString("title"),
                rs.getString("author"),
                rs.getString("category"),
                rs.getString("publisher"),
                rs.getInt("publication_year"),
                rs.getString("shelf_location"),
                rs.getInt("total_copies"),
                rs.getInt("available_copies")
        );
    }

    private BorrowRecord mapBorrowRecord(ResultSet rs) throws SQLException {
        return new BorrowRecord(
                rs.getInt("id"),
                rs.getInt("book_id"),
                rs.getString("book_title"),
                rs.getString("book_author"),
                rs.getString("borrower_name"),
                rs.getString("borrower_type"),
                rs.getString("borrower_contact"),
                rs.getString("borrower_id_number"),
                rs.getString("borrow_date"),
                rs.getString("due_date"),
                rs.getString("return_date"),
                rs.getString("assigned_staff"),
                rs.getString("status")
        );
    }
}
