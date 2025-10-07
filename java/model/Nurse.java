package com.rmit.healthcare.model;

/**
 * Nurse class with medication administration privileges.
 * Design Decision: Implements specific nurse permissions and shift management.
 */
public class Nurse extends Staff {
    private static final long serialVersionUID = 1L;
    
    private String department;
    private int yearsOfExperience;
    
    public Nurse(String id, String name, int age, String gender,
                 String username, String password, String department) {
        super(id, name, age, gender, username, password);
        this.department = department;
        this.yearsOfExperience = 0;
    }
    
    @Override
    public boolean canPrescribe() { return false; }
    
    @Override
    public boolean canAdminister() { return true; }
    
    @Override
    public boolean canManageStaff() { return false; }
    
    @Override
    public boolean canManagePatients() { return true; }
    
    @Override
    public String getRole() { return "NURSE"; }
    
    // Getters and Setters
    public String getDepartment() { return department; }
    public int getYearsOfExperience() { return yearsOfExperience; }
    
    public void setDepartment(String department) {
        this.department = department;
    }
    
    public void setYearsOfExperience(int years) {
        if (years < 0) {
            throw new IllegalArgumentException("Years of experience cannot be negative");
        }
        this.yearsOfExperience = years;
    }
}