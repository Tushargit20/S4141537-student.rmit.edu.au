// ============= CareHome.java =============
package com.rmit.healthcare.service;
import java.time.LocalDateTime;
import com.rmit.healthcare.exception.NotOnRosterException;

import com.rmit.healthcare.model.*;
import com.rmit.healthcare.dao.*;
import com.rmit.healthcare.exception.*;
import java.sql.SQLException;
import java.time.*;
import java.util.*;
import java.util.logging.Logger;
import java.util.logging.Level;


/**
 * Main service class managing the healthcare system.
 * Design Decision: Facade pattern to provide unified interface to subsystems.
 * Implements Singleton pattern for centralized management.
 */
public class CareHome {
	
	  private static final Logger LOGGER = Logger.getLogger(CareHome.class.getName());
	    private static CareHome instance;
     
    
    private StaffDAO staffDAO;
    private PatientDAO patientDAO;
    private BedDAO bedDAO;
    private PrescriptionDAO prescriptionDAO;
    private ActionLogDAO actionLogDAO;
    
    private List<Ward> wards;
    private Map<String, List<Shift>> staffShifts;
    private Staff currentUser;
    
    private CareHome() {
        this.staffDAO = new StaffDAO();
        this.patientDAO = new PatientDAO();
        this.bedDAO = new BedDAO();
        this.prescriptionDAO = new PrescriptionDAO();
        this.actionLogDAO = new ActionLogDAO();
        this.staffShifts = new HashMap<>();
        
        loadWardsAndBeds();
    }
    
    public static synchronized CareHome getInstance() {
        if (instance == null) {
            instance = new CareHome();
        }
        return instance;
    }
    
    private void loadWardsAndBeds() {
        try {
            this.wards = bedDAO.getWardsWithRooms();
        } catch (SQLException e) {
            e.printStackTrace();
            this.wards = new ArrayList<>();
        }
    }
    
    // Patient Management
    public void admitPatient(Patient patient, String bedId) 
            throws BedOccupiedException, UnauthorizedAccessException, SQLException,NotOnRosterException {
        
    	validateStaffOnShift("ADMIT_PATIENT");
    	
        if (currentUser == null || !currentUser.canManagePatients()) {
            throw new UnauthorizedAccessException(
                "Unauthorized: Only authorized staff can admit patients",
                currentUser != null ? currentUser.getId() : "UNKNOWN",
                "ADMIT_PATIENT",
                "Patient: " + patient.getId()
            );
        }
        
        // Check bed availability
        Bed bed = bedDAO.getBedById(bedId);
        if (bed == null || bed.isOccupied()) {
            throw new BedOccupiedException("Bed " + bedId + " is not available");
        }
        
        // Add patient to database
        patientDAO.addPatient(patient);
        
        // Assign bed
        bedDAO.assignPatientToBed(patient.getId(), bedId);
        
        // Log action
        logAction("ADMIT_PATIENT", "PATIENT", patient.getId(), 
                 "Admitted to bed " + bedId);
        
        // Reload ward structure
        loadWardsAndBeds();
    }
    
    public void dischargePatient(String patientId) 
            throws UnauthorizedAccessException, SQLException {
        
        if (currentUser == null || !currentUser.canManagePatients()) {
            throw new UnauthorizedAccessException(
                "Unauthorized: Only authorized staff can discharge patients"
            );
        }
        
        Patient patient = patientDAO.getById(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found: " + patientId);
        }
        
        // Archive patient data before discharge
        archivePatientData(patient);
        
        // Release bed
        if (patient.getCurrentBedId() != null) {
            bedDAO.releaseBed(patient.getCurrentBedId());
        }
        
        // Mark patient as discharged
        patientDAO.dischargePatient(patientId);
        
        // Log action
        logAction("DISCHARGE_PATIENT", "PATIENT", patientId, 
                 "Patient discharged");
        
        // Reload ward structure
        loadWardsAndBeds();
    }
    
    public void transferPatient(String patientId, String toBedId) 
            throws UnauthorizedAccessException, BedOccupiedException, SQLException,NotOnRosterException {
        
    	 validateStaffOnShift("TRANSFER_PATIENT");
        if (currentUser == null || !(currentUser instanceof Nurse)) {
            throw new UnauthorizedAccessException(
                "Unauthorized: Only nurses can transfer patients"
            );
        }
        
        Patient patient = patientDAO.getById(patientId);
        if (patient == null || patient.isDischarged()) {
            throw new IllegalArgumentException("Invalid patient for transfer");
        }
        
        String fromBedId = patient.getCurrentBedId();
        
        // Validate new bed
        Bed toBed = bedDAO.getBedById(toBedId);
        if (toBed == null || toBed.isOccupied()) {
            throw new BedOccupiedException("Target bed is not available");
        }
        
        // Perform transfer
        bedDAO.transferPatient(patientId, fromBedId, toBedId);
        
        // Log action
        logAction("TRANSFER_PATIENT", "PATIENT", patientId, 
                 String.format("Transferred from %s to %s", fromBedId, toBedId));
        
        // Reload ward structure
        loadWardsAndBeds();
    }
    
    // Prescription Management
    public void addPrescription(Prescription prescription) 
            throws UnauthorizedAccessException, SQLException {
        
        if (currentUser == null || !currentUser.canPrescribe()) {
            throw new UnauthorizedAccessException(
                "Unauthorized: Only doctors can add prescriptions"
            );
        }
        
        // Verify patient exists and is active
        Patient patient = patientDAO.getById(prescription.getPatientId());
        if (patient == null || patient.isDischarged()) {
            throw new IllegalArgumentException("Invalid patient for prescription");
        }
        
        // Add prescription
        prescriptionDAO.addPrescription(prescription);
        
        // Log action
        logAction("ADD_PRESCRIPTION", "PRESCRIPTION", prescription.getPrescriptionId(),
                 "Prescription added for patient " + prescription.getPatientId());
    }
    
    // Medication Administration
    public void administerMedication(MedicationRecord record) 
            throws UnauthorizedAccessException, SQLException,NotOnRosterException {
        
      

        if (currentUser == null || !currentUser.canAdminister()) {
            throw new UnauthorizedAccessException(
                "Unauthorized: Only nurses can administer medication"
            );
        }
        
        // Change this to use NotOnRosterException
        if (!isStaffOnDuty(currentUser.getId())) {
            throw new NotOnRosterException(
                "Staff member " + currentUser.getId() + " is not on duty"
            );
        }

        
        // Add medication record
        prescriptionDAO.addMedicationRecord(record);
        
        // Log action
        logAction("ADMINISTER_MEDICATION", "MEDICATION", record.getRecordId(),
                 "Medication administered to patient " + record.getPatientId());
    }
    
    // Staff Management
    public void addStaff(Staff staff) 
            throws UnauthorizedAccessException, SQLException {
        
        if (currentUser == null || !currentUser.canManageStaff()) {
            throw new UnauthorizedAccessException(
                "Unauthorized: Only managers can add staff"
            );
        }
        
        // Check for duplicate username
        if (staffDAO.authenticate(staff.getUsername(), "") != null) {
            throw new IllegalArgumentException("Username already exists");
        }
        
        // Add staff
        staffDAO.addStaff(staff);
        
        // Log action
        logAction("ADD_STAFF", "STAFF", staff.getId(),
                 "Added " + staff.getRole() + ": " + staff.getName());
    }
    
    public void updateStaffPassword(String staffId, String newPassword) 
            throws UnauthorizedAccessException, SQLException {
        
        if (currentUser == null || 
            (!currentUser.canManageStaff() && !currentUser.getId().equals(staffId))) {
            throw new UnauthorizedAccessException(
                "Unauthorized: Cannot update password"
            );
        }
        
        Staff staff = staffDAO.getById(staffId);
        if (staff == null) {
            throw new IllegalArgumentException("Staff not found");
        }
        
        staff.setPassword(newPassword);
        staffDAO.updateStaff(staff);
        
        // Log action
        logAction("UPDATE_PASSWORD", "STAFF", staffId, "Password updated");
    }
    
    // Shift Management
    public void assignShift(Shift shift) 
            throws InvalidShiftException, SQLException {
        
        if (currentUser == null || !currentUser.canManageStaff()) {
            throw new IllegalStateException("Unauthorized: Only managers can assign shifts");
        }
        
        // Validate shift doesn't exceed 8 hours
        if (shift.getShiftHours() > 8) {
            throw new InvalidShiftException(
                shift.getStaffId(),
                shift.getDayOfWeek(),
                (int) shift.getShiftHours()
            );
        }
        
        // Check for existing shifts on the same day
        List<Shift> dayShifts = getStaffShiftsForDay(shift.getStaffId(), shift.getDayOfWeek());
        int totalHours = dayShifts.stream()
            .mapToInt(s -> (int) s.getShiftHours())
            .sum();
        
        if (totalHours + shift.getShiftHours() > 8) {
            throw new InvalidShiftException(
                shift.getStaffId(),
                shift.getDayOfWeek(),
                (int) (totalHours + shift.getShiftHours())
            );
        }
        
        // Add shift
        ShiftDAO shiftDAO = new ShiftDAO();
        shiftDAO.addShift(shift);
        
        // Update local cache
        staffShifts.computeIfAbsent(shift.getStaffId(), k -> new ArrayList<>()).add(shift);
        
        // Log action
        logAction("ASSIGN_SHIFT", "SHIFT", shift.getShiftId(),
                 String.format("Assigned %s shift to %s on %s",
                     shift.getShiftType(), shift.getStaffId(), shift.getDayOfWeek()));
    }
    
    public boolean isStaffOnDuty(String staffId) {
        LocalDateTime now = LocalDateTime.now();
        List<Shift> shifts = staffShifts.get(staffId);
        
        if (shifts == null) {
            // Load shifts from database
            try {
                ShiftDAO shiftDAO = new ShiftDAO();
                shifts = shiftDAO.getShiftsByStaffId(staffId);
                staffShifts.put(staffId, shifts);
            } catch (SQLException e) {
                return false;
            }
        }
        
        return shifts.stream().anyMatch(shift -> shift.isStaffOnDuty(now));
    }
    
    private void validateStaffOnShift(String action) throws NotOnRosterException {
        if (currentUser == null) {
            throw new NotOnRosterException("No user logged in");
        }
        
        // Skip validation for managers
        if (currentUser instanceof Manager) {
            return;
        }
        
        if (!isStaffOnDuty(currentUser.getId())) {
            throw new NotOnRosterException(
                String.format("Staff %s (%s) is not on shift. Cannot perform: %s",
                    currentUser.getName(), currentUser.getId(), action)
            );
        }
    }
    
    private List<Shift> getStaffShiftsForDay(String staffId, DayOfWeek day) {
        List<Shift> shifts = staffShifts.get(staffId);
        if (shifts == null) {
            return new ArrayList<>();
        }
        
        return shifts.stream()
            .filter(s -> s.getDayOfWeek() == day)
            .toList();
    }
    
    // Compliance Check
    public void checkCompliance() throws ComplianceException {
        ComplianceException complianceEx = new ComplianceException("SHIFT_COMPLIANCE");
        
        try {
            ShiftDAO shiftDAO = new ShiftDAO();
            
            // 1. Check nurse shifts - must have coverage for both shifts each day
            List<Staff> nurses = staffDAO.getStaffByRole("NURSE");
            
            // Check each nurse doesn't exceed 8 hours per day
            for (Staff nurse : nurses) {
                List<Shift> shifts = shiftDAO.getShiftsByStaffId(nurse.getId());
                Map<DayOfWeek, Double> dailyHours = new HashMap<>();
                
                for (Shift shift : shifts) {
                    double hours = dailyHours.getOrDefault(shift.getDayOfWeek(), 0.0);
                    hours += shift.getShiftHours();
                    
                    if (hours > 8) {
                        complianceEx.addViolation(
                            String.format("Nurse %s (%s) exceeds 8-hour limit on %s (%.1f hours)",
                                nurse.getName(), nurse.getId(), shift.getDayOfWeek(), hours)
                        );
                    }
                    dailyHours.put(shift.getDayOfWeek(), hours);
                }
            }
            
            // 2. Check nurse coverage for required shifts
            for (DayOfWeek day : DayOfWeek.values()) {
                boolean hasMorningShift = false;  // 8am-4pm
                boolean hasEveningShift = false;  // 2pm-10pm
                
                for (Staff nurse : nurses) {
                    List<Shift> shifts = shiftDAO.getShiftsByStaffId(nurse.getId());
                    for (Shift shift : shifts) {
                        if (shift.getDayOfWeek() == day) {
                            if (shift.getShiftType().equals("MORNING")) {
                                hasMorningShift = true;
                            } else if (shift.getShiftType().equals("AFTERNOON")) {
                                hasEveningShift = true;
                            }
                        }
                    }
                }
                
                if (!hasMorningShift) {
                    complianceEx.addViolation("No nurse coverage for morning shift (8am-4pm) on " + day);
                }
                if (!hasEveningShift) {
                    complianceEx.addViolation("No nurse coverage for evening shift (2pm-10pm) on " + day);
                }
            }
            
            // 3. Check doctor coverage - at least 1 hour per day
            List<Staff> doctors = staffDAO.getStaffByRole("DOCTOR");
            for (DayOfWeek day : DayOfWeek.values()) {
                boolean hasDoctorCoverage = false;
                
                for (Staff doctor : doctors) {
                    List<Shift> shifts = shiftDAO.getShiftsByStaffId(doctor.getId());
                    if (shifts.stream().anyMatch(s -> s.getDayOfWeek() == day && s.getShiftHours() >= 1)) {
                        hasDoctorCoverage = true;
                        break;
                    }
                }
                
                if (!hasDoctorCoverage) {
                    complianceEx.addViolation("No doctor coverage (minimum 1 hour) on " + day);
                }
            }
            
            // Throw exception if any violations found
            if (!complianceEx.getViolations().isEmpty()) {
                LOGGER.warning("Compliance check failed with " + complianceEx.getViolations().size() + " violations");
                throw complianceEx;
            }
            
            LOGGER.info("Compliance check passed - all shift requirements met");
            
        } catch (SQLException e) {
            throw new ComplianceException("Unable to check compliance: " + e.getMessage());
        }
    }
    
    // Bed Allocation
    public Bed findAvailableBed(String gender, boolean needsIsolation) {
        for (Ward ward : wards) {
            Bed available = ward.findAvailableBed(gender, needsIsolation);
            if (available != null) {
                return available;
            }
        }
        return null;
    }
    
    // Archive patient data
    private void archivePatientData(Patient patient) throws SQLException {
        // Archive to separate table or file
        // This would typically involve moving data to an archive table
        // For now, we'll just log it
        
        StringBuilder archiveData = new StringBuilder();
        archiveData.append("Patient Archive: ").append(patient.getId()).append("\n");
        archiveData.append("Name: ").append(patient.getName()).append("\n");
        archiveData.append("Admission: ").append(patient.getAdmissionDate()).append("\n");
        archiveData.append("Condition: ").append(patient.getMedicalCondition()).append("\n");
        
        // Archive prescriptions
        List<Prescription> prescriptions = prescriptionDAO.getPatientPrescriptions(patient.getId());
        archiveData.append("Prescriptions: ").append(prescriptions.size()).append("\n");
        
        // Archive medication history
        List<MedicationRecord> records = prescriptionDAO.getPatientMedicationRecords(patient.getId());
        archiveData.append("Medication Records: ").append(records.size()).append("\n");
        
        // Save to archive (could be file or database)
        DataPersistenceService.getInstance().archivePatientData(patient.getId(), archiveData.toString());
    }
    
    // Logging
    private void logAction(String action, String entityType, String entityId, String details) {
        try {
            String staffId = currentUser != null ? currentUser.getId() : "SYSTEM";
            ActionLog log = new ActionLog(
                UUID.randomUUID().toString(),
                staffId,
                action,
                entityType,
                entityId,
                details
            );
            
            actionLogDAO.addLog(log);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    
    // Getters and Setters
    public void setCurrentUser(Staff user) {
        this.currentUser = user;
    }
    
    public Staff getCurrentUser() {
        return currentUser;
    }
    
    public List<Ward> getWards() {
        return new ArrayList<>(wards);
    }
    
    public List<Patient> getAllActivePatients() throws SQLException {
        return patientDAO.getAllActivePatients();
    }
    
    public List<Staff> getAllStaff() throws SQLException {
        return staffDAO.getAllStaff();
    }
}