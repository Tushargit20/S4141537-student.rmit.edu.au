package com.rmit.healthcare.exception;

/**
 * Exception thrown when staff attempts action while not on roster/shift.
 * Design Decision: Specific exception for shift validation failures.
 */
public class NotOnRosterException extends Exception {
    private String staffId;
    private String attemptedAction;
    
    public NotOnRosterException(String message) {
        super(message);
    }
    
    public NotOnRosterException(String message, String staffId, String attemptedAction) {
        super(message);
        this.staffId = staffId;
        this.attemptedAction = attemptedAction;
    }
    
    public String getStaffId() {
        return staffId;
    }
    
    public String getAttemptedAction() {
        return attemptedAction;
    }
}