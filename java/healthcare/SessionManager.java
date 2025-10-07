package com.rmit.healthcare.util;

import com.rmit.healthcare.model.User;
import com.rmit.healthcare.model.Staff;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

public class SessionManager {
    
    private static SessionManager instance;
    private User currentUser;
    private Staff currentStaff;
    private LocalDateTime loginTime;
    private Map<String, Object> sessionData;
    private static final int SESSION_TIMEOUT_MINUTES = 30;
    
    private SessionManager() {
        this.sessionData = new HashMap<>();
    }
    
    public static synchronized SessionManager getInstance() {
        if (instance == null) {
            instance = new SessionManager();
        }
        return instance;
    }
    
    /**
     * Start session with User object
     */
    public void startSession(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null");
        }
        
        this.currentUser = user;
        this.currentStaff = null; // Clear staff when using User
        this.loginTime = LocalDateTime.now();
        this.sessionData.clear();
        
        user.updateLastLogin();
        
        sessionData.put("userId", user.getId());
        sessionData.put("username", user.getUsername());
        sessionData.put("userRole", user.getRole());
        sessionData.put("fullName", user.getName());
        
        System.out.println("Session started for user: " + user.getUsername());
    }
    
    /**
     * Start session with Staff object
     */
    public void startSession(Staff staff) {
        if (staff == null) {
            throw new IllegalArgumentException("Staff cannot be null");
        }
        
        this.currentStaff = staff;
        // Create a User object from Staff for compatibility
        this.currentUser = new User(
            staff.getId(), 
            staff.getName(), 
            staff.getUsername(), 
            staff.getPassword(), 
            staff.getRole()
        );
        this.loginTime = LocalDateTime.now();
        this.sessionData.clear();
        
        sessionData.put("userId", staff.getId());
        sessionData.put("username", staff.getUsername());
        sessionData.put("userRole", staff.getRole());
        sessionData.put("fullName", staff.getName());
        
        System.out.println("Session started for staff: " + staff.getUsername());
    }
    
    /**
     * Get current user as Staff object
     */
    public Staff getCurrentStaff() {
        if (!isSessionActive()) {
            return null;
        }
        return currentStaff;
    }
    
    /**
     * Get current user as User object
     */
    public User getCurrentUser() {
        if (!isSessionActive()) {
            return null;
        }
        return currentUser;
    }
    
    /**
     * End the current session
     */
    public void endSession() {
        this.currentUser = null;
        this.currentStaff = null;
        this.loginTime = null;
        this.sessionData.clear();
        System.out.println("Session ended");
    }
    
    /**
     * Check if there is an active session
     */
    public boolean isSessionActive() {
        if ((currentUser == null && currentStaff == null) || loginTime == null) {
            return false;
        }
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime timeoutTime = loginTime.plusMinutes(SESSION_TIMEOUT_MINUTES);
        
        if (now.isAfter(timeoutTime)) {
            System.out.println("Session timed out");
            endSession();
            return false;
        }
        
        return true;
    }
    
    /**
     * Refresh session to prevent timeout
     */
    public void refreshSession() {
        if (isSessionActive()) {
            this.loginTime = LocalDateTime.now();
            System.out.println("Session refreshed");
        }
    }
    
    /**
     * Get the user ID of the current session
     */
    public String getCurrentUserId() {
        if (!isSessionActive()) {
            return null;
        }
        return currentUser != null ? currentUser.getId() : 
               (currentStaff != null ? currentStaff.getId() : null);
    }
    
    /**
     * Get the username of the current session
     */
    public String getCurrentUsername() {
        if (!isSessionActive()) {
            return null;
        }
        return currentUser != null ? currentUser.getUsername() : 
               (currentStaff != null ? currentStaff.getUsername() : null);
    }
    
    /**
     * Check if current user has specific role
     */
    public boolean hasRole(String role) {
        if (!isSessionActive()) {
            return false;
        }
        
        if (currentUser != null) {
            return currentUser.hasRole(role);
        } else if (currentStaff != null) {
            return currentStaff.getRole().equalsIgnoreCase(role);
        }
        
        return false;
    }
    
    /**
     * Store custom data in session
     */
    public void setSessionData(String key, Object value) {
        if (isSessionActive()) {
            sessionData.put(key, value);
        }
    }
    
    /**
     * Retrieve custom data from session
     */
    public Object getSessionData(String key) {
        if (!isSessionActive()) {
            return null;
        }
        return sessionData.get(key);
    }
    
    /**
     * Get session duration in minutes
     */
    public long getSessionDurationMinutes() {
        if (!isSessionActive()) {
            return 0;
        }
        
        LocalDateTime now = LocalDateTime.now();
        return java.time.Duration.between(loginTime, now).toMinutes();
    }
    
    /**
     * Get remaining session time in minutes
     */
    public long getRemainingSessionMinutes() {
        if (!isSessionActive()) {
            return 0;
        }
        
        long duration = getSessionDurationMinutes();
        return Math.max(0, SESSION_TIMEOUT_MINUTES - duration);
    }
    
    /**
     * Check if session is about to expire (less than 5 minutes remaining)
     */
    public boolean isSessionAboutToExpire() {
        return getRemainingSessionMinutes() <= 5;
    }
    
    /**
     * Get login time
     */
    public LocalDateTime getLoginTime() {
        return loginTime;
    }
    
    /**
     * Get session timeout in minutes
     */
    public static int getSessionTimeoutMinutes() {
        return SESSION_TIMEOUT_MINUTES;
    }
    
    /**
     * Clear all sessions (for testing purposes)
     */
    public void clearAllSessions() {
        endSession();
        instance = null;
    }
    
    @Override
    public String toString() {
        if (!isSessionActive()) {
            return "SessionManager: No active session";
        }
        
        return String.format("SessionManager: User=%s, Role=%s, Duration=%d minutes, Remaining=%d minutes",
                getCurrentUsername(),
                sessionData.get("userRole"),
                getSessionDurationMinutes(),
                getRemainingSessionMinutes());
    }

    public void setCurrentStaff(Staff staff) {
        if (staff == null) {
            throw new IllegalArgumentException("Staff cannot be null");
        }
        
        this.currentStaff = staff;
        // Create a User object from Staff for compatibility
        this.currentUser = new User(
            staff.getId(), 
            staff.getName(), 
            staff.getUsername(), 
            staff.getPassword(), 
            staff.getRole()
        );
        this.loginTime = LocalDateTime.now();
        
        // Update session data
        sessionData.put("userId", staff.getId());
        sessionData.put("username", staff.getUsername());
        sessionData.put("userRole", staff.getRole());
        sessionData.put("fullName", staff.getName());
        
        System.out.println("Current staff set: " + staff.getUsername());
    }
}