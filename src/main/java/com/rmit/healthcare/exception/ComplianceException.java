// ============= ComplianceException.java =============
package com.rmit.healthcare.exception;

import java.util.List;
import java.util.ArrayList;

/**
 * Exception thrown when system state violates compliance regulations.
 * Design Decision: Aggregates multiple compliance violations for comprehensive reporting.
 */
public class ComplianceException extends Exception {
    private List<String> violations;
    private String complianceType;
    
    public ComplianceException(String complianceType) {
        super("Compliance check failed for: " + complianceType);
        this.complianceType = complianceType;
        this.violations = new ArrayList<>();
    }
    
    public ComplianceException(String complianceType, List<String> violations) {
        super(String.format("Compliance check failed for %s with %d violations", 
              complianceType, violations.size()));
        this.complianceType = complianceType;
        this.violations = new ArrayList<>(violations);
    }
    
    public void addViolation(String violation) {
        violations.add(violation);
    }
    
    // Getters
    public List<String> getViolations() { return new ArrayList<>(violations); }
    public String getComplianceType() { return complianceType; }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("ComplianceException: ").append(complianceType).append("\n");
        sb.append("Violations:\n");
        for (String violation : violations) {
            sb.append("  - ").append(violation).append("\n");
        }
        return sb.toString();
    }
}