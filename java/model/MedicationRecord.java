// ============= MedicationRecord.java =============
package com.rmit.healthcare.model;

import java.io.Serializable;
import java.util.Date;

/**
 * Records when medications were administered.
 * Design Decision: Audit trail for medication administration.
 * Immutable after creation for data integrity.
 */
public class MedicationRecord implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String recordId;
    private String patientId;
    private String nurseId;
    private String prescriptionId;
    private Medicine medicine;
    private Date administeredTime;
    private Date scheduledTime;
    private String notes;
    private boolean wasAdministered;
    private String reasonNotGiven; // If medication wasn't given
    
    public MedicationRecord(String recordId, String patientId, String nurseId, 
                          String prescriptionId, Medicine medicine, 
                          Date scheduledTime) {
        this.recordId = recordId;
        this.patientId = patientId;
        this.nurseId = nurseId;
        this.prescriptionId = prescriptionId;
        this.medicine = medicine;
        this.scheduledTime = scheduledTime;
        this.wasAdministered = false;
    }
    
    public void markAsAdministered(String notes) {
        this.administeredTime = new Date();
        this.wasAdministered = true;
        this.notes = notes;
    }
    
    public void markAsNotGiven(String reason) {
        this.wasAdministered = false;
        this.reasonNotGiven = reason;
    }
    
    // Getters
    public String getRecordId() { return recordId; }
    public String getPatientId() { return patientId; }
    public String getNurseId() { return nurseId; }
    public String getPrescriptionId() { return prescriptionId; }
    public Medicine getMedicine() { return medicine; }
    public Date getAdministeredTime() { return administeredTime; }
    public Date getScheduledTime() { return scheduledTime; }
    public String getNotes() { return notes; }
    public boolean wasAdministered() { return wasAdministered; }
    public String getReasonNotGiven() { return reasonNotGiven; }
}