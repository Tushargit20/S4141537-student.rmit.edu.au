// ============= AuthenticationService.java =============
package com.rmit.healthcare.service;

import com.rmit.healthcare.dao.StaffDAO;
import com.rmit.healthcare.dao.ActionLogDAO;
import com.rmit.healthcare.model.ActionLog;
import com.rmit.healthcare.model.Staff;
import com.rmit.healthcare.util.SessionManager;
import java.sql.SQLException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Service for authentication and session management.
 * Design Decision: Centralized authentication with security features.
 * Implements password hashing, session management, and login attempt tracking.
 */
public class AuthenticationService {
    private static final Logger LOGGER = Logger.getLogger(AuthenticationService.class.getName());
    private static AuthenticationService instance;
    
    private StaffDAO staffDAO;
    private ActionLogDAO actionLogDAO;
    
    // Login attempt tracking
    private Map<String, LoginAttemptInfo> loginAttempts;
    
    // Configuration
    private static final int MAX_LOGIN_ATTEMPTS = 3;
    private static final long LOCKOUT_DURATION_MS = 30 * 60 * 1000; // 30 minutes
    private static final long SESSION_TIMEOUT_MS = 8 * 60 * 60 * 1000; // 8 hours
    
    // Active sessions
    private Map<String, SessionInfo> activeSessions;
    
    private AuthenticationService() {
        this.staffDAO = new StaffDAO();
        this.actionLogDAO = new ActionLogDAO();
        this.loginAttempts = new ConcurrentHashMap<>();
        this.activeSessions = new ConcurrentHashMap<>();
        
        // Start session cleanup thread
        startSessionCleanupThread();
    }
    
    public static synchronized AuthenticationService getInstance() {
        if (instance == null) {
            instance = new AuthenticationService();
        }
        return instance;
    }
    
    /**
     * Authenticate user with username and password
     */
    public AuthenticationResult authenticate(String username, String password, String ipAddress) {
        try {
            // Check if account is locked
            if (isAccountLocked(username)) {
                LoginAttemptInfo attemptInfo = loginAttempts.get(username);
                long remainingTime = getRemainingLockTime(attemptInfo);
                
                logFailedLogin(username, ipAddress, "Account locked");
                
                return new AuthenticationResult(false, null, 
                    String.format("Account locked. Please try again in %d minutes.", 
                                  remainingTime / (60 * 1000)));
            }
            
            // Hash the password for comparison
            String hashedPassword = hashPassword(password);
            
            // Attempt authentication
            Staff staff = staffDAO.authenticate(username, hashedPassword);
            
            if (staff != null) {
                // Check if staff is active
                if (!staff.isActive()) {
                    logFailedLogin(username, ipAddress, "Inactive account");
                    return new AuthenticationResult(false, null, 
                        "Your account is inactive. Please contact administrator.");
                }
                
                // Successful login
                clearLoginAttempts(username);
                String sessionId = createSession(staff, ipAddress);
                
                // Set current user in session manager
                SessionManager.getInstance().startSession(staff);
                
                // Log successful login
                logSuccessfulLogin(staff.getId(), ipAddress);
                
                LOGGER.info("Successful login for user: " + username);
                
                return new AuthenticationResult(true, staff, "Login successful", sessionId);
                
            } else {
                // Failed login
                recordFailedAttempt(username);
                logFailedLogin(username, ipAddress, "Invalid credentials");
                
                LoginAttemptInfo attemptInfo = loginAttempts.get(username);
                int remainingAttempts = MAX_LOGIN_ATTEMPTS - attemptInfo.attemptCount;
                
                if (remainingAttempts > 0) {
                    return new AuthenticationResult(false, null, 
                        String.format("Invalid username or password. %d attempts remaining.", 
                                      remainingAttempts));
                } else {
                    return new AuthenticationResult(false, null, 
                        "Account has been locked due to multiple failed login attempts.");
                }
            }
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database error during authentication", e);
            return new AuthenticationResult(false, null, 
                "System error. Please try again later.");
        }
    }
    
    /**
     * Change user password
     */
    public boolean changePassword(String staffId, String oldPassword, String newPassword) {
        try {
            Staff staff = staffDAO.getById(staffId);
            
            if (staff == null) {
                return false;
            }
            
            // Verify old password
            String hashedOldPassword = hashPassword(oldPassword);
            if (!staff.getPassword().equals(hashedOldPassword)) {
                LOGGER.warning("Password change failed - incorrect old password for user: " + staffId);
                return false;
            }
            
            // Validate new password
            String passwordError = validatePassword(newPassword);
            if (passwordError != null) {
                LOGGER.warning("Password change failed - " + passwordError);
                return false;
            }
            
            // Update password
            String hashedNewPassword = hashPassword(newPassword);
            staff.setPassword(hashedNewPassword);
            
            boolean updated = staffDAO.updateStaff(staff);
            
            if (updated) {
                // Log password change
                actionLogDAO.logDataAccess(staffId, "PASSWORD_CHANGE", "STAFF", staffId, 
                    "Password changed successfully");
                LOGGER.info("Password changed for user: " + staffId);
            }
            
            return updated;
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error changing password", e);
            return false;
        }
    }
    
    /**
     * Reset user password (admin function)
     */
    public String resetPassword(String staffId, String adminId) {
        try {
            Staff staff = staffDAO.getById(staffId);
            Staff admin = staffDAO.getById(adminId);
            
            if (staff == null || admin == null || !admin.canManageStaff()) {
                return null;
            }
            
            // Generate temporary password
            String tempPassword = generateTemporaryPassword();
            String hashedPassword = hashPassword(tempPassword);
            
            staff.setPassword(hashedPassword);
            staffDAO.updateStaff(staff);
            
            // Clear any login attempts
            clearLoginAttempts(staff.getUsername());
            
            // Log password reset
            actionLogDAO.logDataAccess(adminId, "PASSWORD_RESET", "STAFF", staffId, 
                "Password reset by administrator");
            
            LOGGER.info("Password reset for user: " + staffId + " by admin: " + adminId);
            
            return tempPassword;
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error resetting password", e);
            return null;
        }
    }
    
    /**
     * Logout user
     */
    public void logout(String sessionId) {
        SessionInfo session = activeSessions.remove(sessionId);
        
        if (session != null) {
            // Log logout
            try {
                actionLogDAO.logDataAccess(session.staff.getId(), "LOGOUT", "SESSION", 
                    sessionId, "User logged out");
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Error logging logout", e);
            }
            
            // Clear session manager
            SessionManager.getInstance().endSession();
            
            LOGGER.info("User logged out: " + session.staff.getUsername());
        }
    }
    
    /**
     * Validate session
     */
    public boolean isSessionValid(String sessionId) {
        SessionInfo session = activeSessions.get(sessionId);
        
        if (session == null) {
            return false;
        }
        
        // Check session timeout
        long sessionAge = System.currentTimeMillis() - session.loginTime;
        if (sessionAge > SESSION_TIMEOUT_MS) {
            activeSessions.remove(sessionId);
            return false;
        }
        
        // Update last activity
        session.lastActivity = System.currentTimeMillis();
        return true;
    }
    
    /**
     * Get current user from session
     */
    public Staff getCurrentUser(String sessionId) {
        SessionInfo session = activeSessions.get(sessionId);
        return session != null ? session.staff : null;
    }
    
    /**
     * Hash password using SHA-256
     */
    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(password.getBytes());
            
            StringBuilder sb = new StringBuilder();
            for (byte b : hashedBytes) {
                sb.append(String.format("%02x", b));
            }
            
            return sb.toString();
            
        } catch (NoSuchAlgorithmException e) {
            LOGGER.log(Level.SEVERE, "Error hashing password", e);
            // Fallback to plain text (not recommended for production)
            return password;
        }
    }
    
    /**
     * Validate password strength
     */
    private String validatePassword(String password) {
        if (password == null || password.length() < 6) {
            return "Password must be at least 6 characters long";
        }
        
        // Additional validation rules can be added
        // - Must contain uppercase
        // - Must contain number
        // - Must contain special character
        
        return null; // Valid password
    }
    
    /**
     * Generate temporary password
     */
    private String generateTemporaryPassword() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%";
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder();
        
        for (int i = 0; i < 10; i++) {
            password.append(chars.charAt(random.nextInt(chars.length())));
        }
        
        return password.toString();
    }
    
    /**
     * Check if account is locked
     */
    private boolean isAccountLocked(String username) {
        LoginAttemptInfo attemptInfo = loginAttempts.get(username);
        
        if (attemptInfo == null) {
            return false;
        }
        
        if (attemptInfo.attemptCount >= MAX_LOGIN_ATTEMPTS) {
            long timeSinceLock = System.currentTimeMillis() - attemptInfo.lastAttemptTime;
            
            if (timeSinceLock < LOCKOUT_DURATION_MS) {
                return true;
            } else {
                // Lockout period expired, clear attempts
                loginAttempts.remove(username);
                return false;
            }
        }
        
        return false;
    }
    
    /**
     * Get remaining lock time in milliseconds
     */
    private long getRemainingLockTime(LoginAttemptInfo attemptInfo) {
        if (attemptInfo == null) {
            return 0;
        }
        
        long timeSinceLock = System.currentTimeMillis() - attemptInfo.lastAttemptTime;
        long remaining = LOCKOUT_DURATION_MS - timeSinceLock;
        
        return remaining > 0 ? remaining : 0;
    }
    
    /**
     * Record failed login attempt
     */
    private void recordFailedAttempt(String username) {
        LoginAttemptInfo attemptInfo = loginAttempts.computeIfAbsent(username, 
            k -> new LoginAttemptInfo());
        
        attemptInfo.attemptCount++;
        attemptInfo.lastAttemptTime = System.currentTimeMillis();
        
        if (attemptInfo.attemptCount >= MAX_LOGIN_ATTEMPTS) {
            LOGGER.warning("Account locked due to multiple failed attempts: " + username);
        }
    }
    
    /**
     * Clear login attempts for user
     */
    private void clearLoginAttempts(String username) {
        loginAttempts.remove(username);
    }
    
    /**
     * Create new session
     */
    private String createSession(Staff staff, String ipAddress) {
        String sessionId = UUID.randomUUID().toString();
        
        SessionInfo session = new SessionInfo();
        session.sessionId = sessionId;
        session.staff = staff;
        session.ipAddress = ipAddress;
        session.loginTime = System.currentTimeMillis();
        session.lastActivity = System.currentTimeMillis();
        
        activeSessions.put(sessionId, session);
        
        return sessionId;
    }
    
    /**
     * Log successful login
     */
    private void logSuccessfulLogin(String staffId, String ipAddress) {
        try {
            actionLogDAO.logLoginAttempt(staffId, true, ipAddress);
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Error logging successful login", e);
        }
    }
    
    /**
     * Log failed login
     */
    private void logFailedLogin(String username, String ipAddress, String reason) {
        try {
            ActionLog log = new ActionLog(
                UUID.randomUUID().toString(),
                username,
                "LOGIN_FAILED",
                "AUTHENTICATION",
                username,
                "Failed login: " + reason
            );
            log.setIpAddress(ipAddress);
            actionLogDAO.addLog(log);
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Error logging failed login", e);
        }
    }
    
    /**
     * Start session cleanup thread
     */
    private void startSessionCleanupThread() {
        Thread cleanupThread = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(60000); // Check every minute
                    
                    // Remove expired sessions
                    long now = System.currentTimeMillis();
                    activeSessions.entrySet().removeIf(entry -> {
                        SessionInfo session = entry.getValue();
                        long sessionAge = now - session.loginTime;
                        long inactiveTime = now - session.lastActivity;
                        
                        // Remove if session expired or inactive for too long
                        return sessionAge > SESSION_TIMEOUT_MS || 
                               inactiveTime > (60 * 60 * 1000); // 1 hour inactivity
                    });
                    
                } catch (InterruptedException e) {
                    break;
                }
            }
        });
        
        cleanupThread.setDaemon(true);
        cleanupThread.start();
    }
    
    /**
     * Get active sessions count
     */
    public int getActiveSessionCount() {
        return activeSessions.size();
    }
    
    /**
     * Get all active sessions (admin function)
     */
    public List<SessionInfo> getActiveSessions() {
        return new ArrayList<>(activeSessions.values());
    }
    
    /**
     * Force logout a user (admin function)
     */
    public boolean forceLogout(String username, String adminId) {
        try {
            Staff admin = staffDAO.getById(adminId);
            if (admin == null || !admin.canManageStaff()) {
                return false;
            }
            
            // Find and remove user's session
            for (Map.Entry<String, SessionInfo> entry : activeSessions.entrySet()) {
                if (entry.getValue().staff.getUsername().equals(username)) {
                    logout(entry.getKey());
                    
                    // Log forced logout
                    actionLogDAO.logDataAccess(adminId, "FORCE_LOGOUT", "STAFF", 
                        username, "User forcibly logged out by administrator");
                    
                    return true;
                }
            }
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error during forced logout", e);
        }
        
        return false;
    }
    
    /**
     * Inner class for login attempt tracking
     */
    private static class LoginAttemptInfo {
        int attemptCount = 0;
        long lastAttemptTime = 0;
    }
    
    /**
     * Inner class for session information
     */
    public static class SessionInfo {
        public String sessionId;
        public Staff staff;
        public String ipAddress;
        public long loginTime;
        public long lastActivity;
        
        public long getSessionDuration() {
            return System.currentTimeMillis() - loginTime;
        }
    }
    
    /**
     * Authentication result class
     */
    public static class AuthenticationResult {
        public final boolean success;
        public final Staff user;
        public final String message;
        public final String sessionId;
        
        public AuthenticationResult(boolean success, Staff user, String message) {
            this(success, user, message, null);
        }
        
        public AuthenticationResult(boolean success, Staff user, String message, String sessionId) {
            this.success = success;
            this.user = user;
            this.message = message;
            this.sessionId = sessionId;
        }
    }
}