package org.cnpl.library.model;

/**
 * Represents a library staff member or registered patron.
 */
public class User {
    private int id;
    private String username;
    private String fullName;
    private String role; // LIBRARIAN, STAFF, READER
    private String idNumber;
    private String emailOrContact;

    public User() {}

    public User(int id, String username, String fullName, String role, String idNumber, String emailOrContact) {
        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.idNumber = idNumber;
        this.emailOrContact = emailOrContact;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getIdNumber() { return idNumber; }
    public void setIdNumber(String idNumber) { this.idNumber = idNumber; }

    public String getEmailOrContact() { return emailOrContact; }
    public void setEmailOrContact(String emailOrContact) { this.emailOrContact = emailOrContact; }
}
