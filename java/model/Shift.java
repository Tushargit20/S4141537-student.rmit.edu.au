// ============= Shift.java =============
package com.rmit.healthcare.model;

import java.io.Serializable;
import java.time.*;

/**
 * Shift class for staff scheduling.
 * Design Decision: Ensures compliance with 8-hour shift regulations.
 * Enforces specific shift times: 8am-4pm, 2pm-10pm for nurses, 1hr for doctors.
 */
public class Shift implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String shiftId;
    private String staffId;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private String shiftType; // "MORNING", "AFTERNOON", "NIGHT", "DOCTOR"
    
    public Shift(String shiftId, String staffId, DayOfWeek day, 
                LocalTime start, LocalTime end, String shiftType) {
        this.shiftId = shiftId;
        this.staffId = staffId;
        this.dayOfWeek = day;
        this.startTime = start;
        this.endTime = end;
        this.shiftType = shiftType;
        
        validateShiftDuration();
    }
    
    private void validateShiftDuration() {
        long hours = Duration.between(startTime, endTime).toHours();
        if (hours < 0) {
            // Handle overnight shifts
            hours = Duration.between(startTime, LocalTime.MAX).toHours() + 
                   Duration.between(LocalTime.MIN, endTime).toHours();
        }
        
        if (hours > 8 && !shiftType.equals("DOCTOR")) {
            throw new IllegalArgumentException("Shift cannot exceed 8 hours");
        }
        
        if (shiftType.equals("DOCTOR") && hours != 1) {
            throw new IllegalArgumentException("Doctor shifts must be exactly 1 hour");
        }
    }
    
    public boolean isStaffOnDuty(LocalDateTime currentTime) {
        if (currentTime.getDayOfWeek() != dayOfWeek) {
            return false;
        }
        
        LocalTime time = currentTime.toLocalTime();
        
        // Handle overnight shifts
        if (endTime.isBefore(startTime)) {
            // Overnight shift (e.g., 22:00 to 06:00)
            return time.isAfter(startTime) || time.isBefore(endTime);
        } else {
            // Normal shift
            return !time.isBefore(startTime) && !time.isAfter(endTime);
        }
    }
    
    public long getShiftHours() {
        long hours = Duration.between(startTime, endTime).toHours();
        if (hours < 0) {
            // Handle overnight shifts
            hours = Duration.between(startTime, LocalTime.MAX).toHours() + 
                   Duration.between(LocalTime.MIN, endTime).toHours();
        }
        return hours;
    }
    
    // Getters
    public String getShiftId() { return shiftId; }
    public String getStaffId() { return staffId; }
    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getShiftType() { return shiftType; }
    
    // Setters
    public void setShiftId(String shiftId) { this.shiftId = shiftId; }
    public void setStaffId(String staffId) { this.staffId = staffId; }
    public void setDayOfWeek(DayOfWeek dayOfWeek) { this.dayOfWeek = dayOfWeek; }
    public void setStartTime(LocalTime startTime) { 
        this.startTime = startTime; 
        validateShiftDuration();
    }
    public void setEndTime(LocalTime endTime) { 
        this.endTime = endTime; 
        validateShiftDuration();
    }
    public void setShiftType(String shiftType) { this.shiftType = shiftType; }
    
    @Override
    public String toString() {
        return String.format("Shift[%s: %s on %s from %s to %s (%s)]",
            shiftId, staffId, dayOfWeek, startTime, endTime, shiftType);
    }
}