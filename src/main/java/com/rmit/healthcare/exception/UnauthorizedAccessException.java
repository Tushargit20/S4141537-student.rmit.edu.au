// ============= UnauthorizedAccessException.java =============
package com.rmit.healthcare.exception;

/**
 * Exception thrown when a staff member attempts an unauthorized action.
 * Design Decision: Custom exception for precise error handling and security logging.
 */
public class UnauthorizedAccessException extends Exception {
    private String staffId;
    private String attemptedAction;
    private String resource;
    
    public UnauthorizedAccessException(String message, String staffId, 
                                      String attemptedAction, String resource) {
        super(message);
        this.staffId = staffId;
        this.attemptedAction = attemptedAction;
        this.resource = resource;
    }
    
    public UnauthorizedAccessException(String message) {
        super(message);
    }
    
    // Getters for logging purposes
    public String getStaffId() { return staffId; }
    public String getAttemptedAction() { return attemptedAction; }
    public String getResource() { return resource; }
    
    @Override
    public String toString() {
        return String.format("UnauthorizedAccessException: Staff %s attempted %s on %s - %s",
            staffId, attemptedAction, resource, getMessage());
    }
}