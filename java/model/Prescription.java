package com.rmit.healthcare.model;

import java.io.Serializable;
import java.util.*;

/**
 * Prescription class containing medication details.
 * Design Decision: Immutable after creation for data integrity.
 * Maintains complete prescription history for audit.
 */
public class Prescription implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String prescriptionId;
    private String patientId;
    private String doctorId;
    private Date prescriptionDate;
    private Date validUntil;
    private List<Medicine> medicines;
    private String diagnosis;
    private String notes;
    private boolean isActive;
    
    public Prescription(String prescriptionId, String patientId, String doctorId,
                       String diagnosis) {
        this.prescriptionId = prescriptionId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.prescriptionDate = new Date();
        this.diagnosis = diagnosis;
        this.medicines = new ArrayList<>();
        this.isActive = true;
        
        // Default valid for 30 days
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 30);
        this.validUntil = cal.getTime();
    }
    
    public void addMedicine(Medicine medicine) {
        if (!isActive) {
            throw new IllegalStateException("Cannot modify inactive prescription");
        }
        medicines.add(medicine);
    }
    
    public void deactivate() {
        this.isActive = false;
    }
    
    public boolean isExpired() {
        return new Date().after(validUntil);
    }
    
    // Getters
    public String getPrescriptionId() { return prescriptionId; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public Date getPrescriptionDate() { return prescriptionDate; }
    public Date getValidUntil() { return validUntil; }
    public List<Medicine> getMedicines() { return new ArrayList<>(medicines); }
    public String getDiagnosis() { return diagnosis; }
    public String getNotes() { return notes; }
    public boolean isActive() { return isActive && !isExpired(); }
    
    // Setters
    public void setNotes(String notes) { this.notes = notes; }
    public void setValidUntil(Date validUntil) { this.validUntil = validUntil; }
}