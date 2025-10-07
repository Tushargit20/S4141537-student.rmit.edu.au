// ============= InvalidShiftException.java =============
package com.rmit.healthcare.exception;

import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * Exception thrown when shift assignments violate regulations.
 * Design Decision: Ensures compliance with work hour regulations.
 */
public class InvalidShiftException extends Exception {
    private String staffId;
    private DayOfWeek day;
    private int totalHours;
    
    public InvalidShiftException(String staffId, DayOfWeek day, int totalHours) {
        super(String.format("Invalid shift assignment for staff %s on %s. " +
              "Total hours (%d) exceeds 8-hour limit.", staffId, day, totalHours));
        this.staffId = staffId;
        this.day = day;
        this.totalHours = totalHours;
    }
    
    public InvalidShiftException(String message) {
        super(message);
    }
    
    // Getters
    public String getStaffId() { return staffId; }
    public DayOfWeek getDay() { return day; }
    public int getTotalHours() { return totalHours; }
}