package com.rmit.healthcare.model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * User class representing system users (staff members).
 * Handles authentication and role-based access control.
 */
public class User implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String id;
    private String name;
    private String username;
    private String password; // In production, this should be hashed
    private String role; // ADMIN, DOCTOR, NURSE, RECEPTIONIST
    private String email;
    private String phone;
    private boolean isActive;
    private LocalDateTime lastLogin;
    private LocalDateTime createdAt;
    
    // Constructors
    public User() {
        this.isActive = true;
        this.createdAt = LocalDateTime.now();
    }
    
    public User(String id, String name, String username, String password, String role) {
        this.id = id;
        this.name = name;
        this.username = username;
        this.password = password;
        this.role = role;
        this.isActive = true;
        this.createdAt = LocalDateTime.now();
    }
    
    public User(String id, String name, String username, String password, String role, 
                String email, String phone) {
        this(id, name, username, password, role);
        this.email = email;
        this.phone = phone;
    }
    
    // Authentication method
    public boolean authenticate(String password) {
        return this.password != null && this.password.equals(password);
    }
    
    // Authorization methods
    public boolean hasRole(String requiredRole) {
        return this.role != null && this.role.equalsIgnoreCase(requiredRole);
    }
    
    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(this.role);
    }
    
    public boolean isDoctor() {
        return "DOCTOR".equalsIgnoreCase(this.role);
    }
    
    public boolean isNurse() {
        return "NURSE".equalsIgnoreCase(this.role);
    }
    
    public boolean isReceptionist() {
        return "RECEPTIONIST".equalsIgnoreCase(this.role);
    }
    
    public boolean canAccessPatientData() {
        return isAdmin() || isDoctor() || isNurse();
    }
    
    public boolean canEditPatientData() {
        return isAdmin() || isDoctor();
    }
    
    public boolean canManageBeds() {
        return isAdmin() || isNurse();
    }
    
    public boolean canManageUsers() {
        return isAdmin();
    }
    
    // Getters and Setters
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getPassword() {
        return password;
    }
    
    public void setPassword(String password) {
        this.password = password;
    }
    
    public String getRole() {
        return role;
    }
    
    public void setRole(String role) {
        this.role = role;
    }
    
    public String getEmail() {
        return email;
    }
    
    public void setEmail(String email) {
        this.email = email;
    }
    
    public String getPhone() {
        return phone;
    }
    
    public void setPhone(String phone) {
        this.phone = phone;
    }
    
    public boolean isActive() {
        return isActive;
    }
    
    public void setActive(boolean active) {
        isActive = active;
    }
    
    public LocalDateTime getLastLogin() {
        return lastLogin;
    }
    
    public void setLastLogin(LocalDateTime lastLogin) {
        this.lastLogin = lastLogin;
    }
    
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
    
    // Update last login timestamp
    public void updateLastLogin() {
        this.lastLogin = LocalDateTime.now();
    }
    
    @Override
    public String toString() {
        return String.format("User[id=%s, name=%s, username=%s, role=%s, active=%s]",
                id, name, username, role, isActive);
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        User user = (User) obj;
        return id != null && id.equals(user.id);
    }
    
    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }
}