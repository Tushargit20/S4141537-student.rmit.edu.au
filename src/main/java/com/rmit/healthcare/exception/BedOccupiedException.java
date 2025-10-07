// ============= BedOccupiedException.java =============
package com.rmit.healthcare.exception;

/**
 * Exception thrown when attempting to assign a patient to an occupied bed.
 * Design Decision: Specific exception for bed allocation conflicts.
 */
public class BedOccupiedException extends Exception {
    private String bedId;
    private String currentOccupantId;
    private String attemptedPatientId;
    
    public BedOccupiedException(String bedId, String currentOccupantId, 
                                String attemptedPatientId) {
        super(String.format("Bed %s is already occupied by patient %s. Cannot assign patient %s.",
              bedId, currentOccupantId, attemptedPatientId));
        this.bedId = bedId;
        this.currentOccupantId = currentOccupantId;
        this.attemptedPatientId = attemptedPatientId;
    }
    
    public BedOccupiedException(String message) {
        super(message);
    }
    
    // Getters
    public String getBedId() { return bedId; }
    public String getCurrentOccupantId() { return currentOccupantId; }
    public String getAttemptedPatientId() { return attemptedPatientId; }
}