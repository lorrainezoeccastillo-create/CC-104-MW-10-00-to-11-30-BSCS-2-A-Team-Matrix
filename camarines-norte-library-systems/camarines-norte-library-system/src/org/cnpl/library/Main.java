package org.cnpl.library;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.cnpl.library.db.DatabaseManager;
import org.cnpl.library.model.Book;
import org.cnpl.library.service.LibraryService;
import org.cnpl.library.ui.HtmlRenderer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.*;


public class Main {
    private static final int PORT = 8080;
    private static final String HOST = "127.0.0.1"; 
    private final LibraryService libraryService;

    public Main() {
        DatabaseManager dbManager = new DatabaseManager();
        this.libraryService = new LibraryService(dbManager);
    }

    public static void main(String[] args) {
        try {
            Main app = new Main();
            app.startServer();
        } catch (Exception e) {
            System.err.println("[Main] Failed to start library server: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void startServer() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(HOST, PORT), 0);

        
        server.createContext("/css/style.css", new StaticCssHandler());

     
        server.createContext("/", new RootHandler());
        server.createContext("/dashboard", new DashboardHandler());
        server.createContext("/books", new BooksHandler());
        server.createContext("/books/add", new AddBookHandler());
        server.createContext("/books/edit", new EditBookHandler());
        server.createContext("/books/delete", new DeleteBookHandler());
        server.createContext("/borrow", new BorrowHandler());
        server.createContext("/return", new ReturnHandler());
        server.createContext("/records", new RecordsHandler());
        server.createContext("/duedates", new DueDatesHandler());
        server.createContext("/settings", new SettingsHandler());
        server.createContext("/settings/theme", new ThemeToggleHandler());
        server.createContext("/settings/reset", new ResetSettingsHandler());

        server.setExecutor(null); 
        server.start();

        System.out.println("==================================================================");
        System.out.println(" CAMARINES NORTE PROVINCIAL LIBRARY OVERHAULED SYSTEM");
        System.out.println(" Presented by The Matrix | Localized Offline Library Terminal");
        System.out.println(" Enhanced: Overdue Tracking | Violations | Red Tags | Notifs");
        System.out.println("==================================================================");
        System.out.println(" Server running locally at: http://" + HOST + ":" + PORT + "/");
        System.out.println(" Press Ctrl+C in this terminal to stop the server.");
        System.out.println("==================================================================");
    }


    private static Map<String, String> parseQueryParams(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.trim().isEmpty()) return params;

        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf("=");
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String value = idx < pair.length() - 1 ? URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8) : "";
                params.put(key, value);
            } else if (idx == -1 && !pair.isEmpty()) {
                params.put(URLDecoder.decode(pair, StandardCharsets.UTF_8), "");
            }
        }
        return params;
    }

    private static Map<String, String> parseFormData(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] data = new byte[1024];
        int nRead;
        while ((nRead = is.read(data, 0, data.length)) != -1) {
            buffer.write(data, 0, nRead);
        }
        String body = new String(buffer.toByteArray(), StandardCharsets.UTF_8);
        return parseQueryParams(body);
    }

    private static void sendHtmlResponse(HttpExchange exchange, int statusCode, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendRedirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(303, -1);
    }


    private class RootHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("/".equals(exchange.getRequestURI().getPath())) {
                sendRedirect(exchange, "/dashboard");
            } else {
                exchange.sendResponseHeaders(404, -1);
            }
        }
    }

    private static class StaticCssHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Path path = Paths.get("web/css/style.css");
            if (!Files.exists(path)) {
                path = Paths.get("camarines-norte-library-system/web/css/style.css");
            }
            if (Files.exists(path)) {
                byte[] bytes = Files.readAllBytes(path);
                exchange.getResponseHeaders().set("Content-Type", "text/css; charset=UTF-8");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            } else {
                exchange.sendResponseHeaders(404, -1);
            }
        }
    }

    private class DashboardHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            libraryService.refreshCache();
            Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
            String staffFilter = query.get("staffFilter");
            String msg = query.get("msg");
            String type = query.get("type");
            String html = HtmlRenderer.renderDashboard(libraryService, staffFilter, msg, type);
            sendHtmlResponse(exchange, 200, html);
        }
    }

    private class BooksHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            libraryService.refreshCache();
            Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
            String q = query.get("q");
            String cat = query.get("category");
            String avail = query.get("availability");
            String msg = query.get("msg");
            String type = query.get("type");
            String html = HtmlRenderer.renderBooksCatalog(libraryService, q, cat, avail, msg, type);
            sendHtmlResponse(exchange, 200, html);
        }
    }

    private class AddBookHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                libraryService.refreshCache();
                Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
                String msg = query.get("msg");
                String type = query.get("type");
                String html = HtmlRenderer.renderAddBookForm(libraryService, msg, type);
                sendHtmlResponse(exchange, 200, html);
            } else if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> form = parseFormData(exchange);
                try {
                    String isbn = form.getOrDefault("isbn", "").trim();
                    String title = form.getOrDefault("title", "").trim();
                    String author = form.getOrDefault("author", "").trim();
                    String category = form.getOrDefault("category", "").trim();
                    String publisher = form.getOrDefault("publisher", "").trim();
                    int year = 2024;
                    try { year = Integer.parseInt(form.getOrDefault("publicationYear", "2024")); } catch (Exception ignored) {}
                    String shelf = form.getOrDefault("shelfLocation", "").trim();
                    int copies = 1;
                    try { copies = Integer.parseInt(form.getOrDefault("totalCopies", "1")); } catch (Exception ignored) {}

                    Book book = new Book(0, isbn, title, author, category, publisher, year, shelf, copies, copies);
                    boolean ok = libraryService.addBook(book);
                    if (ok) {
                        sendRedirect(exchange, "/books?msg=" + URLDecoder.decode("Book+added+successfully!", StandardCharsets.UTF_8) + "&type=success");
                    } else {
                        sendRedirect(exchange, "/books/add?msg=" + URLDecoder.decode("Failed+to+add+book.+ISBN+might+already+exist.", StandardCharsets.UTF_8) + "&type=error");
                    }
                } catch (Exception e) {
                    sendRedirect(exchange, "/books/add?msg=Error+processing+request&type=error");
                }
            }
        }
    }

    private class EditBookHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                libraryService.refreshCache();
                Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
                int id = 0;
                try { id = Integer.parseInt(query.getOrDefault("id", "0")); } catch (Exception ignored) {}
                Book book = libraryService.getBookById(id);
                if (book == null) {
                    sendRedirect(exchange, "/books?msg=Book+not+found&type=error");
                    return;
                }
                String html = HtmlRenderer.renderEditBookForm(libraryService, book, query.get("msg"), query.get("type"));
                sendHtmlResponse(exchange, 200, html);
            } else if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> form = parseFormData(exchange);
                try {
                    int id = Integer.parseInt(form.get("id"));
                    Book existing = libraryService.getBookById(id);
                    if (existing == null) {
                        sendRedirect(exchange, "/books?msg=Book+not+found&type=error");
                        return;
                    }

                    int totalCopies = Integer.parseInt(form.get("totalCopies"));
                    int diff = totalCopies - existing.getTotalCopies();
                    int newAvailable = Math.max(0, existing.getAvailableCopies() + diff);

                    existing.setIsbn(form.get("isbn"));
                    existing.setTitle(form.get("title"));
                    existing.setAuthor(form.get("author"));
                    existing.setCategory(form.get("category"));
                    existing.setPublisher(form.get("publisher"));
                    try { existing.setPublicationYear(Integer.parseInt(form.get("publicationYear"))); } catch (Exception ignored) {}
                    existing.setShelfLocation(form.get("shelfLocation"));
                    existing.setTotalCopies(totalCopies);
                    existing.setAvailableCopies(newAvailable);

                    boolean ok = libraryService.updateBook(existing);
                    if (ok) {
                        sendRedirect(exchange, "/books?msg=Book+updated+successfully&type=success");
                    } else {
                        sendRedirect(exchange, "/books/edit?id=" + id + "&msg=Failed+to+update+book&type=error");
                    }
                } catch (Exception e) {
                    sendRedirect(exchange, "/books?msg=Invalid+form+data&type=error");
                }
            }
        }
    }

    private class DeleteBookHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> form = parseFormData(exchange);
                try {
                    int id = Integer.parseInt(form.get("id"));
                    boolean ok = libraryService.deleteBook(id);
                    if (ok) {
                        sendRedirect(exchange, "/books?msg=Book+deleted+from+records&type=success");
                    } else {
                        sendRedirect(exchange, "/books?msg=Failed+to+delete+book&type=error");
                    }
                } catch (Exception e) {
                    sendRedirect(exchange, "/books?msg=Error+deleting+book&type=error");
                }
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        }
    }

    private class BorrowHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
                int bookId = 0;
                try { bookId = Integer.parseInt(query.getOrDefault("bookId", "0")); } catch (Exception ignored) {}
                Book book = libraryService.getBookById(bookId);
                if (book == null || !book.isAvailable()) {
                    sendRedirect(exchange, "/books?msg=Book+is+currently+unavailable+for+loan&type=warning");
                    return;
                }
                String html = HtmlRenderer.renderBorrowForm(book, libraryService, query.get("msg"), query.get("type"));
                sendHtmlResponse(exchange, 200, html);
            } else if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> form = parseFormData(exchange);
                try {
                    int bookId = Integer.parseInt(form.get("bookId"));
                    String borrowerName = form.get("borrowerName");
                    String borrowerType = form.get("borrowerType");
                    String idNumber = form.get("idNumber");
                    String contact = form.get("contact");
                    String assignedStaff = form.get("assignedStaff");
                    String borrowDate = form.get("borrowDate");
                    String dueDate = form.get("dueDate");

                    boolean ok = libraryService.borrowBook(bookId, borrowerName, borrowerType, contact, idNumber, borrowDate, dueDate, assignedStaff);
                    if (ok) {
                        sendRedirect(exchange, "/dashboard?msg=Book+loan+recorded+successfully!+Due+on+" + dueDate + "&type=success");
                    } else {
                        sendRedirect(exchange, "/books?msg=Failed+to+borrow+book.+Check+availability.&type=error");
                    }
                } catch (Exception e) {
                    sendRedirect(exchange, "/books?msg=Error+processing+borrow+transaction&type=error");
                }
            }
        }
    }

    private class ReturnHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> form = parseFormData(exchange);
                try {
                    int recordId = Integer.parseInt(form.get("recordId"));
                    String returnDate = form.getOrDefault("returnDate", LocalDate.now().toString());
                    boolean ok = libraryService.returnBook(recordId, returnDate);
                    if (ok) {
                        sendRedirect(exchange, "/records?msg=Book+returned+and+inventory+restocked+successfully!&type=success");
                    } else {
                        sendRedirect(exchange, "/records?msg=Failed+to+process+return+transaction&type=error");
                    }
                } catch (Exception e) {
                    sendRedirect(exchange, "/records?msg=Error+processing+return&type=error");
                }
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        }
    }

    private class RecordsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            libraryService.refreshCache();
            Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
            String status = query.get("status");
            String msg = query.get("msg");
            String type = query.get("type");
            String html = HtmlRenderer.renderRecordsHistory(libraryService, status, msg, type);
            sendHtmlResponse(exchange, 200, html);
        }
    }

    private class DueDatesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            libraryService.refreshCache();
            Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
            String msg = query.get("msg");
            String type = query.get("type");
            String html = HtmlRenderer.renderDueDatesMonitor(libraryService, msg, type);
            sendHtmlResponse(exchange, 200, html);
        }
    }

    private class SettingsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                libraryService.refreshCache();
                Map<String, String> query = parseQueryParams(exchange.getRequestURI().getQuery());
                String msg = query.get("msg");
                String type = query.get("type");
                String html = HtmlRenderer.renderSettings(libraryService, msg, type);
                sendHtmlResponse(exchange, 200, html);
            } else if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> form = parseFormData(exchange);
                try {
                    String theme = form.getOrDefault("theme", "light");
                    int defaultLoanDays = Integer.parseInt(form.getOrDefault("defaultLoanDays", "7"));
                    int dueSoonDays = Integer.parseInt(form.getOrDefault("dueSoonDays", "3"));
                    int redTagThreshold = Integer.parseInt(form.getOrDefault("redTagThreshold", "2"));
                    String libraryName = form.getOrDefault("libraryName", "Camarines Norte Provincial Library");
                    String terminalLocation = form.getOrDefault("terminalLocation", "Provincial Capitol Compound, Daet");

                    boolean ok = libraryService.updateSettings(theme, defaultLoanDays, dueSoonDays, redTagThreshold, libraryName, terminalLocation);
                    if (ok) {
                        sendRedirect(exchange, "/settings?msg=System+settings+saved+successfully!&type=success");
                    } else {
                        sendRedirect(exchange, "/settings?msg=Failed+to+save+settings&type=error");
                    }
                } catch (Exception e) {
                    sendRedirect(exchange, "/settings?msg=Invalid+settings+values&type=error");
                }
            }
        }
    }

    private class ThemeToggleHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                Map<String, String> form = parseFormData(exchange);
                String theme = form.getOrDefault("theme", "light");
                String returnTo = form.getOrDefault("returnTo", "/dashboard");
                if (!returnTo.startsWith("/") || returnTo.startsWith("//")) {
                    returnTo = "/dashboard";
                }
                libraryService.setTheme(theme);
                sendRedirect(exchange, returnTo);
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        }
    }

    private class ResetSettingsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                boolean ok = libraryService.resetSettings();
                if (ok) {
                    sendRedirect(exchange, "/settings?msg=Settings+reset+to+defaults+(Light+Mode)!&type=success");
                } else {
                    sendRedirect(exchange, "/settings?msg=Failed+to+reset+settings&type=error");
                }
            } else {
                exchange.sendResponseHeaders(405, -1);
            }
        }
    }
}
