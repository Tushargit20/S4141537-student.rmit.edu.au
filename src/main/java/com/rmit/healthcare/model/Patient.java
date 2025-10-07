package com.rmit.healthcare.model;

import java.io.Serializable;
import java.util.*;

/**
 * Patient class containing medical history and prescriptions.
 * Design Decision: Composition over inheritance for medical records.
 * Maintains complete medical history for audit purposes.
 */
public class Patient extends Person {
    private static final long serialVersionUID = 1L;
    
    private Date admissionDate;
    private Date dischargeDate;
    private String medicalCondition;
    private boolean needsIsolation;
    private String currentBedId;
    private boolean isDischarged;
    private List<Prescription> prescriptions;
    private List<MedicationRecord> medicationHistory;
    private String emergencyContact;
    private String emergencyPhone;
    private String medicareNumber;  // ADD THIS
    private String phone;           // ADD THIS
    
    public Patient(String id, String name, int age, String gender,
                   String medicalCondition, boolean needsIsolation) {
        super(id, name, age, gender);
        this.admissionDate = new Date();
        this.medicalCondition = medicalCondition;
        this.needsIsolation = needsIsolation;
        this.isDischarged = false;
        this.prescriptions = new ArrayList<>();
        this.medicationHistory = new ArrayList<>();
    }
    
    // Methods
    public void addPrescription(Prescription prescription) {
        if (isDischarged) {
            throw new IllegalStateException("Cannot add prescription to discharged patient");
        }
        prescriptions.add(prescription);
    }
    
    public void addMedicationRecord(MedicationRecord record) {
        if (isDischarged) {
            throw new IllegalStateException("Cannot add medication record to discharged patient");
        }
        medicationHistory.add(record);
    }
    
    public void discharge() {
        this.isDischarged = true;
        this.dischargeDate = new Date();
        this.currentBedId = null;
    }
    
    // Getters
    public Date getAdmissionDate() { return admissionDate; }
    public Date getDischargeDate() { return dischargeDate; }
    public String getMedicalCondition() { return medicalCondition; }
    public boolean needsIsolation() { return needsIsolation; }
    public String getCurrentBedId() { return currentBedId; }
    public boolean isDischarged() { return isDischarged; }
    public List<Prescription> getPrescriptions() { 
        return new ArrayList<>(prescriptions); 
    }
    public List<MedicationRecord> getMedicationHistory() { 
        return new ArrayList<>(medicationHistory); 
    }
    public String getEmergencyContact() { return emergencyContact; }
    public String getEmergencyPhone() { return emergencyPhone; }
    
    // ADD THESE NEW GETTERS
    public String getMedicareNumber() { return medicareNumber; }
    public String getPhone() { return phone; }
    
    // Setters
    public void setCurrentBedId(String bedId) { 
        this.currentBedId = bedId; 
    }
    
    public void setMedicalCondition(String condition) {
        this.medicalCondition = condition;
    }
    
    public void setNeedsIsolation(boolean needsIsolation) {
        this.needsIsolation = needsIsolation;
    }
    
    public void setEmergencyContact(String contact, String phone) {
        this.emergencyContact = contact;
        this.emergencyPhone = phone;
    }
    
    public void setAdmissionDate(Date date) {
        this.admissionDate = date;
    }
    
    // ADD THESE NEW SETTERS
    public void setMedicareNumber(String medicareNumber) {
        this.medicareNumber = medicareNumber;
    }
    
    public void setPhone(String phone) {
        this.phone = phone;
    }
}