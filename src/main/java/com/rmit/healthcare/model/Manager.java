// ============= Manager.java =============
package com.rmit.healthcare.model;

/**
 * Manager class with full administrative privileges.
 * Design Decision: Follows Single Responsibility for staff management.
 * Only managers can add/modify staff accounts.
 */
public class Manager extends Staff {
    private static final long serialVersionUID = 1L;
    
    private String department;
    
    public Manager(String id, String name, int age, String gender,
                   String username, String password, String department) {
        super(id, name, age, gender, username, password);
        this.department = department;
    }
    
    public Manager(String id, String name, String password) {
        super(id, name, 45, "M", "manager", password);  // Default values
        this.department = "Administration";
    }

    // Add to Manager.java after the existing constructor:
    public Manager(String id, String name, int age, String gender,
                   String username, String password) {
        super(id, name, age, gender, username, password);
        this.department = "Administration"; // Default department
    }
    
    @Override
    public boolean canPrescribe() { return false; }
    
    @Override
    public boolean canAdminister() { return false; }
    
    @Override
    public boolean canManageStaff() { return true; }
    
    @Override
    public boolean canManagePatients() { return true; }
    
    @Override
    public String getRole() { return "MANAGER"; }
    
    // Getters and Setters
    public String getDepartment() { return department; }
    
    public void setDepartment(String department) {
        this.department = department;
    }
}