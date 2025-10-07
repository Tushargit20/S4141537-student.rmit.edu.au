package com.rmit.healthcare.model;


/**
 * Abstract Staff class extending Person.
 * Design Decision: Template Method pattern for permission checking.
 * Polymorphism enables different staff types with varying permissions.
 */
public abstract class Staff extends Person {
    private static final long serialVersionUID = 1L;
    
    private String username;
    private String password;
    private boolean isActive;
    
    public Staff(String id, String name, int age, String gender, 
                 String username, String password) {
        super(id, name, age, gender);
        setUsername(username);
        setPassword(password);
        this.isActive = true;
    }
    
    // Abstract methods for permission checking (Template Method pattern)
    public abstract boolean canPrescribe();
    public abstract boolean canAdminister();
    public abstract boolean canManageStaff();
    public abstract boolean canManagePatients();
    public abstract String getRole();
    
    // Getters
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public boolean isActive() { return isActive; }
    
    // Setters with validation
    public void setUsername(String username) {
        if (username == null || username.length() < 3) {
            throw new IllegalArgumentException("Username must be at least 3 characters");
        }
        this.username = username;
    }
    
    public void setPassword(String password) {
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }
        this.password = password;
    }
    
    public void setActive(boolean active) {
        this.isActive = active;
    }
    
    public boolean validatePassword(String inputPassword) {
        return password.equals(inputPassword);
    }
}