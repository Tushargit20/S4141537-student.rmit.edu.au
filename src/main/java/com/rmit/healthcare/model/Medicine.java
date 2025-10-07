// ============= Medicine.java =============
package com.rmit.healthcare.model;

import java.io.Serializable;

/**
 * Medicine class representing individual medications.
 * Design Decision: Value object pattern for immutable medicine data.
 */
public class Medicine implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String medicineId;
    private String name;
    private String dosage;
    private String frequency; // e.g., "3 times daily"
    private String administrationTime; // e.g., "08:00, 14:00, 20:00"
    private String route; // e.g., "Oral", "IV", "IM"
    private String instructions;
    
    public Medicine(String medicineId, String name, String dosage, 
                   String frequency, String administrationTime, String route) {
        this.medicineId = medicineId;
        this.name = name;
        this.dosage = dosage;
        this.frequency = frequency;
        this.administrationTime = administrationTime;
        this.route = route;
    }
    
    // Getters
    public String getMedicineId() { return medicineId; }
    public String getName() { return name; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public String getAdministrationTime() { return administrationTime; }
    public String getRoute() { return route; }
    public String getInstructions() { return instructions; }
    
    // Setters
    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }
    
    @Override
    public String toString() {
        return String.format("%s - %s, %s, %s via %s", 
            name, dosage, frequency, administrationTime, route);
    }
}