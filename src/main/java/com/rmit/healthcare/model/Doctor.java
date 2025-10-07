package com.rmit.healthcare.model;

/**
 * Doctor class with prescription privileges.
 * Design Decision: Concrete implementation of Staff with specific permissions.
 * Single Responsibility: Handles doctor-specific operations only.
 */
public class Doctor extends Staff {
    private static final long serialVersionUID = 1L;
    
    private String specialization;
    private String licenseNumber;
    
    public Doctor(String id, String name, int age, String gender,
                  String username, String password, String specialization, 
                  String licenseNumber) {
        super(id, name, age, gender, username, password);
        this.specialization = specialization;
        this.licenseNumber = licenseNumber;
    }
    
    @Override
    public boolean canPrescribe() { return true; }
    
    @Override
    public boolean canAdminister() { return false; }
    
    @Override
    public boolean canManageStaff() { return false; }
    
    @Override
    public boolean canManagePatients() { return true; }
    
    @Override
    public String getRole() { return "DOCTOR"; }
    
    // Getters
    public String getSpecialization() { return specialization; }
    public String getLicenseNumber() { return licenseNumber; }
    
    // Setters
    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }
}