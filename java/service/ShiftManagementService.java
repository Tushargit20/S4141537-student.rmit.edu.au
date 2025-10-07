// ============= ShiftManagementService.java =============
package com.rmit.healthcare.service;

import com.rmit.healthcare.dao.ShiftDAO;
import com.rmit.healthcare.dao.StaffDAO;
import com.rmit.healthcare.dao.ActionLogDAO;
import com.rmit.healthcare.model.*;
import com.rmit.healthcare.exception.*;
import java.sql.SQLException;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.DayOfWeek;

/**
 * Service for managing staff shifts and ensuring compliance.
 * Design Decision: Centralized shift management with validation and compliance checking.
 * Enforces business rules for work hours and coverage requirements.
 */
public class ShiftManagementService {
    private static final Logger LOGGER = Logger.getLogger(ShiftManagementService.class.getName());
    private static ShiftManagementService instance;
    
    private ShiftDAO shiftDAO;
    private StaffDAO staffDAO;
    private ActionLogDAO actionLogDAO;
    
    // Business rules
    private static final int MAX_HOURS_PER_DAY = 8;
    private static final int MAX_HOURS_PER_WEEK = 40;
    private static final int MIN_HOURS_BETWEEN_SHIFTS = 8;
    private static final int MIN_NURSES_PER_SHIFT = 2;
    
    // Shift types and times
    public enum ShiftType {
        MORNING("08:00", "16:00"),
        AFTERNOON("14:00", "22:00"),
        NIGHT("22:00", "06:00"),
        DOCTOR("10:00", "11:00");
        
        public final String startTime;
        public final String endTime;
        
        ShiftType(String startTime, String endTime) {
            this.startTime = startTime;
            this.endTime = endTime;
        }
    }
    
    private ShiftManagementService() {
        this.shiftDAO = new ShiftDAO();
        this.staffDAO = new StaffDAO();
        this.actionLogDAO = new ActionLogDAO();
    }
    
    public static synchronized ShiftManagementService getInstance() {
        if (instance == null) {
            instance = new ShiftManagementService();
        }
        return instance;
    }
    
    /**
     * Assign a shift to a staff member
     */
    public void assignShift(Shift shift, String managerId) 
            throws InvalidShiftException, UnauthorizedAccessException, SQLException {
        
        // Verify manager authorization
        Staff manager = staffDAO.getById(managerId);
        if (manager == null || !manager.canManageStaff()) {
            throw new UnauthorizedAccessException(
                "Unauthorized: Only managers can assign shifts",
                managerId, "ASSIGN_SHIFT", shift.getStaffId()
            );
        }
        
        // Validate shift
        validateShift(shift);
        
        // Check for conflicts
        checkShiftConflicts(shift);
        
        // Check compliance
        checkShiftCompliance(shift);
        
        // Add shift to database
        boolean added = shiftDAO.addShift(shift);
        
        if (added) {
            // Log action
            actionLogDAO.logDataAccess(managerId, "ASSIGN_SHIFT", "SHIFT", 
                shift.getShiftId(), 
                String.format("Assigned %s shift to %s on %s", 
                    shift.getShiftType(), shift.getStaffId(), shift.getDayOfWeek())
            );
            
            LOGGER.info("Shift assigned: " + shift.getShiftId());
        } else {
            throw new SQLException("Failed to assign shift");
        }
    }
    
    /**
     * Remove a shift
     */
    public boolean removeShift(String shiftId, String managerId) 
            throws UnauthorizedAccessException, SQLException {
        
        // Verify manager authorization
        Staff manager = staffDAO.getById(managerId);
        if (manager == null || !manager.canManageStaff()) {
            throw new UnauthorizedAccessException(
                "Unauthorized: Only managers can remove shifts",
                managerId, "REMOVE_SHIFT", shiftId
            );
        }
        
        boolean removed = shiftDAO.deleteShift(shiftId);
        
        if (removed) {
            // Log action
            actionLogDAO.logDataAccess(managerId, "REMOVE_SHIFT", "SHIFT", 
                shiftId, "Shift removed");
            
            LOGGER.info("Shift removed: " + shiftId);
        }
        
        return removed;
    }
    
    /**
     * Update a shift
     */
    public boolean updateShift(Shift shift, String managerId) 
            throws InvalidShiftException, UnauthorizedAccessException, SQLException {
        
        // Verify manager authorization
        Staff manager = staffDAO.getById(managerId);
        if (manager == null || !manager.canManageStaff()) {
            throw new UnauthorizedAccessException(
                "Unauthorized: Only managers can update shifts",
                managerId, "UPDATE_SHIFT", shift.getShiftId()
            );
        }
        
        // Validate and check compliance
        validateShift(shift);
        checkShiftCompliance(shift);
        
        boolean updated = shiftDAO.updateShift(shift);
        
        if (updated) {
            // Log action
            actionLogDAO.logDataAccess(managerId, "UPDATE_SHIFT", "SHIFT", 
                shift.getShiftId(), "Shift updated");
            
            LOGGER.info("Shift updated: " + shift.getShiftId());
        }
        
        return updated;
    }
    
    /**
     * Get shifts for a staff member
     */
    public List<Shift> getStaffShifts(String staffId) throws SQLException {
        return shiftDAO.getShiftsByStaffId(staffId);
    }
    
    /**
     * Get shifts for a specific day
     */
    public List<Shift> getShiftsForDay(DayOfWeek day) throws SQLException {
        return shiftDAO.getShiftsByDay(day);
    }
    
    /**
     * Get current shift for a staff member
     */
    public Shift getCurrentShift(String staffId) throws SQLException {
        LocalDateTime now = LocalDateTime.now();
        List<Shift> shifts = shiftDAO.getShiftsByStaffId(staffId);
        
        for (Shift shift : shifts) {
            if (shift.isStaffOnDuty(now)) {
                return shift;
            }
        }
        
        return null;
    }
    
    /**
     * Check if staff member is currently on duty
     */
    public boolean isStaffOnDuty(String staffId) throws SQLException {
        return getCurrentShift(staffId) != null;
    }
    
    /**
     * Get staff on duty at specific time
     */
    public List<Staff> getStaffOnDuty(LocalDateTime dateTime, String role) throws SQLException {
        List<Staff> onDutyStaff = new ArrayList<>();
        List<Staff> allStaff = staffDAO.getStaffByRole(role);
        
        for (Staff staff : allStaff) {
            List<Shift> shifts = shiftDAO.getShiftsByStaffId(staff.getId());
            
            for (Shift shift : shifts) {
                if (shift.isStaffOnDuty(dateTime)) {
                    onDutyStaff.add(staff);
                    break;
                }
            }
        }
        
        return onDutyStaff;
    }
    
    /**
     * Generate weekly schedule
     */
    public Map<DayOfWeek, List<ShiftAssignment>> generateWeeklySchedule() throws SQLException {
        Map<DayOfWeek, List<ShiftAssignment>> schedule = new LinkedHashMap<>();
        
        for (DayOfWeek day : DayOfWeek.values()) {
            List<ShiftAssignment> daySchedule = new ArrayList<>();
            List<Shift> shifts = getShiftsForDay(day);
            
            for (Shift shift : shifts) {
                Staff staff = staffDAO.getById(shift.getStaffId());
                if (staff != null) {
                    daySchedule.add(new ShiftAssignment(shift, staff));
                }
            }
            
            // Sort by start time
            daySchedule.sort((a, b) -> a.shift.getStartTime().compareTo(b.shift.getStartTime()));
            schedule.put(day, daySchedule);
        }
        
        return schedule;
    }
    
    /**
     * Auto-generate optimal shifts for all staff
     */
    public List<Shift> generateOptimalShifts(LocalDate startDate, LocalDate endDate) 
            throws SQLException {
        List<Shift> generatedShifts = new ArrayList<>();
        
        // Get all active staff
        List<Staff> nurses = staffDAO.getStaffByRole("NURSE");
        List<Staff> doctors = staffDAO.getStaffByRole("DOCTOR");
        
        // Generate nurse shifts (2 shifts per day)
        generatedShifts.addAll(generateNurseShifts(nurses, startDate, endDate));
        
        // Generate doctor shifts (1 hour per day)
        generatedShifts.addAll(generateDoctorShifts(doctors, startDate, endDate));
        
        LOGGER.info("Generated " + generatedShifts.size() + " optimal shifts");
        
        return generatedShifts;
    }
    
    /**
     * Generate nurse shifts ensuring coverage
     */
    private List<Shift> generateNurseShifts(List<Staff> nurses, LocalDate startDate, LocalDate endDate) {
        List<Shift> shifts = new ArrayList<>();
        
        if (nurses.size() < MIN_NURSES_PER_SHIFT * 2) {
            LOGGER.warning("Insufficient nurses for full coverage");
            return shifts;
        }
        
        // Divide nurses into morning and afternoon groups
        int halfSize = nurses.size() / 2;
        List<Staff> morningNurses = nurses.subList(0, halfSize);
        List<Staff> afternoonNurses = nurses.subList(halfSize, nurses.size());
        
        LocalDate currentDate = startDate;
        while (!currentDate.isAfter(endDate)) {
            DayOfWeek day = currentDate.getDayOfWeek();
            
            // Rotate nurses through shifts
            int dayOffset = (int) ChronoUnit.DAYS.between(startDate, currentDate);
            
            // Morning shifts
            for (int i = 0; i < MIN_NURSES_PER_SHIFT && i < morningNurses.size(); i++) {
                int nurseIndex = (dayOffset + i) % morningNurses.size();
                Staff nurse = morningNurses.get(nurseIndex);
                
                Shift morningShift = new Shift(
                    "SH-" + nurse.getId() + "-" + currentDate,
                    nurse.getId(),
                    day,
                    LocalTime.parse(ShiftType.MORNING.startTime),
                    LocalTime.parse(ShiftType.MORNING.endTime),
                    "MORNING"
                );
                shifts.add(morningShift);
            }
            
            // Afternoon shifts
            for (int i = 0; i < MIN_NURSES_PER_SHIFT && i < afternoonNurses.size(); i++) {
                int nurseIndex = (dayOffset + i) % afternoonNurses.size();
                Staff nurse = afternoonNurses.get(nurseIndex);
                
                Shift afternoonShift = new Shift(
                    "SH-" + nurse.getId() + "-" + currentDate + "-PM",
                    nurse.getId(),
                    day,
                    LocalTime.parse(ShiftType.AFTERNOON.startTime),
                    LocalTime.parse(ShiftType.AFTERNOON.endTime),
                    "AFTERNOON"
                );
                shifts.add(afternoonShift);
            }
            
            currentDate = currentDate.plusDays(1);
        }
        
        return shifts;
    }
    
    /**
     * Generate doctor shifts
     */
    private List<Shift> generateDoctorShifts(List<Staff> doctors, LocalDate startDate, LocalDate endDate) {
        List<Shift> shifts = new ArrayList<>();
        
        if (doctors.isEmpty()) {
            LOGGER.warning("No doctors available for shift generation");
            return shifts;
        }
        
        LocalDate currentDate = startDate;
        int doctorIndex = 0;
        
        while (!currentDate.isAfter(endDate)) {
            DayOfWeek day = currentDate.getDayOfWeek();
            Staff doctor = doctors.get(doctorIndex % doctors.size());
            
            Shift doctorShift = new Shift(
                "SH-DOC-" + doctor.getId() + "-" + currentDate,
                doctor.getId(),
                day,
                LocalTime.parse(ShiftType.DOCTOR.startTime),
                LocalTime.parse(ShiftType.DOCTOR.endTime),
                "DOCTOR"
            );
            shifts.add(doctorShift);
            
            doctorIndex++;
            currentDate = currentDate.plusDays(1);
        }
        
        return shifts;
    }
    
    /**
     * Validate shift
     */
    private void validateShift(Shift shift) throws InvalidShiftException {
        // Check shift duration
        long hours = shift.getShiftHours();
        if (hours > MAX_HOURS_PER_DAY) {
            throw new InvalidShiftException(
                shift.getStaffId(),
                shift.getDayOfWeek(),
                (int) hours
            );
        }
        
        // Check if times are valid
        if (shift.getEndTime().isBefore(shift.getStartTime()) && 
            !shift.getShiftType().equals("NIGHT")) {
            throw new InvalidShiftException("Invalid shift times: end time before start time");
        }
    }
    
    /**
     * Check for shift conflicts
     */
    private void checkShiftConflicts(Shift newShift) throws InvalidShiftException, SQLException {
        List<Shift> existingShifts = shiftDAO.getShiftsByStaffId(newShift.getStaffId());
        
        for (Shift existing : existingShifts) {
            if (existing.getDayOfWeek() == newShift.getDayOfWeek()) {
                // Check for time overlap
                if (isTimeOverlap(existing, newShift)) {
                    throw new InvalidShiftException(
                        "Shift conflict: overlapping shifts on " + newShift.getDayOfWeek()
                    );
                }
            }
        }
    }
    
    /**
     * Check if two shifts have time overlap
     */
    private boolean isTimeOverlap(Shift shift1, Shift shift2) {
        LocalTime start1 = shift1.getStartTime();
        LocalTime end1 = shift1.getEndTime();
        LocalTime start2 = shift2.getStartTime();
        LocalTime end2 = shift2.getEndTime();
        
        // Handle overnight shifts
        if (end1.isBefore(start1)) {
            // Shift 1 is overnight
            return !(end2.isBefore(start1) && start2.isAfter(end1));
        } else if (end2.isBefore(start2)) {
            // Shift 2 is overnight
            return !(end1.isBefore(start2) && start1.isAfter(end2));
        } else {
            // Normal shifts
            return !(end1.isBefore(start2) || start1.isAfter(end2));
        }
    }
    
    /**
     * Check shift compliance
     */
    private void checkShiftCompliance(Shift newShift) throws InvalidShiftException, SQLException {
        String staffId = newShift.getStaffId();
        DayOfWeek day = newShift.getDayOfWeek();
        
        // Get all shifts for this staff member on this day
        List<Shift> dayShifts = shiftDAO.getShiftsByStaffId(staffId).stream()
            .filter(s -> s.getDayOfWeek() == day)
            .collect(Collectors.toList());
        
        // Calculate total hours for the day
        long totalHours = dayShifts.stream()
            .mapToLong(Shift::getShiftHours)
            .sum();
        
        totalHours += newShift.getShiftHours();
        
        if (totalHours > MAX_HOURS_PER_DAY) {
            throw new InvalidShiftException(
                staffId, day, (int) totalHours
            );
        }
        
        // Check weekly hours
        long weeklyHours = calculateWeeklyHours(staffId);
        if (weeklyHours + newShift.getShiftHours() > MAX_HOURS_PER_WEEK) {
            throw new InvalidShiftException(
                "Weekly hour limit exceeded for staff: " + staffId
            );
        }
    }
    
    /**
     * Calculate total weekly hours for a staff member
     */
    private long calculateWeeklyHours(String staffId) throws SQLException {
        List<Shift> shifts = shiftDAO.getShiftsByStaffId(staffId);
        return shifts.stream().mapToLong(Shift::getShiftHours).sum();
    }
    
    /**
     * Perform comprehensive compliance check
     */
    public ComplianceReport checkCompliance() throws SQLException {
        ComplianceReport report = new ComplianceReport();
        
        // Check nurse coverage
        for (DayOfWeek day : DayOfWeek.values()) {
            checkDayCoverage(day, report);
        }
        
        // Check staff hours compliance
        List<Staff> allStaff = staffDAO.getAllStaff();
        for (Staff staff : allStaff) {
            checkStaffCompliance(staff, report);
        }
        
        // Check doctor coverage
        checkDoctorCoverage(report);
        
        LOGGER.info("Compliance check completed: " + report.getViolations().size() + " violations found");
        
        return report;
    }
    
    /**
     * Check coverage for a specific day
     */
    private void checkDayCoverage(DayOfWeek day, ComplianceReport report) throws SQLException {
        // Morning shift coverage
        LocalDateTime morningTime = LocalDateTime.now()
            .with(day)
            .withHour(10)
            .withMinute(0);
        
        List<Staff> morningNurses = getStaffOnDuty(morningTime, "NURSE");
        if (morningNurses.size() < MIN_NURSES_PER_SHIFT) {
            report.addViolation(String.format(
                "Insufficient nurse coverage on %s morning shift (%d nurses, minimum %d required)",
                day, morningNurses.size(), MIN_NURSES_PER_SHIFT
            ));
        }
        
        // Afternoon shift coverage
        LocalDateTime afternoonTime = LocalDateTime.now()
            .with(day)
            .withHour(18)
            .withMinute(0);
        
        List<Staff> afternoonNurses = getStaffOnDuty(afternoonTime, "NURSE");
        if (afternoonNurses.size() < MIN_NURSES_PER_SHIFT) {
            report.addViolation(String.format(
                "Insufficient nurse coverage on %s afternoon shift (%d nurses, minimum %d required)",
                day, afternoonNurses.size(), MIN_NURSES_PER_SHIFT
            ));
        }
    }
    
    /**
     * Check staff hours compliance
     */
    private void checkStaffCompliance(Staff staff, ComplianceReport report) throws SQLException {
        List<Shift> shifts = shiftDAO.getShiftsByStaffId(staff.getId());
        
        // Check daily hours
        Map<DayOfWeek, Long> dailyHours = new HashMap<>();
        for (Shift shift : shifts) {
            dailyHours.merge(shift.getDayOfWeek(), shift.getShiftHours(), Long::sum);
        }
        
        for (Map.Entry<DayOfWeek, Long> entry : dailyHours.entrySet()) {
            if (entry.getValue() > MAX_HOURS_PER_DAY) {
                report.addViolation(String.format(
                    "%s exceeds daily hour limit on %s (%d hours)",
                    staff.getName(), entry.getKey(), entry.getValue()
                ));
            }
        }
        
        // Check weekly hours
        long weeklyTotal = shifts.stream().mapToLong(Shift::getShiftHours).sum();
        if (weeklyTotal > MAX_HOURS_PER_WEEK) {
            report.addViolation(String.format(
                "%s exceeds weekly hour limit (%d hours)",
                staff.getName(), weeklyTotal
            ));
        }
    }
    
    /**
     * Check doctor coverage
     */
    private void checkDoctorCoverage(ComplianceReport report) throws SQLException {
        for (DayOfWeek day : DayOfWeek.values()) {
            List<Shift> doctorShifts = shiftDAO.getShiftsByDay(day).stream()
                .filter(s -> s.getShiftType().equals("DOCTOR"))
                .collect(Collectors.toList());
            
            if (doctorShifts.isEmpty()) {
                report.addViolation("No doctor coverage on " + day);
            }
        }
    }
    
    /**
     * Check if staff member is currently on shift
     * @param staffId Staff ID to check
     * @param dateTime Current date/time
     * @return true if staff is on shift
     */
    public boolean isStaffOnShift(String staffId, LocalDateTime dateTime) throws SQLException {
        // Get the current day and time
        DayOfWeek dayOfWeek = dateTime.getDayOfWeek();
        LocalTime currentTime = dateTime.toLocalTime();
        
        // Get staff shifts for this day
        List<Shift> shifts = shiftDAO.getShiftsByStaffId(staffId);
        
        // Check if any shift matches current day and time
        for (Shift shift : shifts) {
            if (shift.getDayOfWeek() == dayOfWeek) {
                LocalTime shiftStart = shift.getStartTime();
                LocalTime shiftEnd = shift.getEndTime();
                
                // Handle overnight shifts (e.g., 22:00 to 06:00)
                if (shiftEnd.isBefore(shiftStart)) {
                    // Overnight shift
                    if (currentTime.isAfter(shiftStart) || currentTime.isBefore(shiftEnd)) {
                        return true;
                    }
                } else {
                    // Normal shift
                    if (!currentTime.isBefore(shiftStart) && !currentTime.isAfter(shiftEnd)) {
                        return true;
                    }
                }
            }
        }
        
        return false;
    }
    
    
    /**
     * Shift assignment wrapper class
     */
    public static class ShiftAssignment {
        public final Shift shift;
        public final Staff staff;
        
        public ShiftAssignment(Shift shift, Staff staff) {
            this.shift = shift;
            this.staff = staff;
        }
    }
    
    /**
     * Compliance report class
     */
    public static class ComplianceReport {
        private List<String> violations = new ArrayList<>();
        private Date reportDate = new Date();
        
        public void addViolation(String violation) {
            violations.add(violation);
        }
        
        public List<String> getViolations() {
            return violations;
        }
        
        public boolean isCompliant() {
            return violations.isEmpty();
        }
        
        public Date getReportDate() {
            return reportDate;
        }
        
        @Override
        public String toString() {
            if (isCompliant()) {
                return "Compliance Report: All checks passed";
            } else {
                return "Compliance Report: " + violations.size() + " violations found:\n" +
                       String.join("\n", violations);
            }
        }
    }
}