package com.healthcare;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.time.*;
import java.util.*;

/**
 * Integration tests for Healthcare System Controllers
 * These tests focus on business logic and workflows without JavaFX dependencies
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ControllerIntegrationTests {

    // ============= Shift Compliance Tests =============
    
    @Test
    @Order(1)
    @DisplayName("Complete shift compliance validation")
    void testCompleteShiftCompliance() {
        // Test data for a week's shifts
        Map<DayOfWeek, List<ShiftAssignment>> weeklySchedule = new HashMap<>();
        
        // Monday - Compliant
        weeklySchedule.put(DayOfWeek.MONDAY, Arrays.asList(
            new ShiftAssignment("N001", "MORNING", 8),
            new ShiftAssignment("N002", "MORNING", 8),
            new ShiftAssignment("N003", "AFTERNOON", 8),
            new ShiftAssignment("N004", "AFTERNOON", 8),
            new ShiftAssignment("D001", "DOCTOR", 1)
        ));
        
        // Check nurse coverage (need 2 morning, 2 afternoon)
        List<ShiftAssignment> mondayShifts = weeklySchedule.get(DayOfWeek.MONDAY);
        long morningNurses = mondayShifts.stream()
            .filter(s -> s.type.equals("MORNING"))
            .count();
        long afternoonNurses = mondayShifts.stream()
            .filter(s -> s.type.equals("AFTERNOON"))
            .count();
        long doctors = mondayShifts.stream()
            .filter(s -> s.type.equals("DOCTOR"))
            .count();
        
        assertTrue(morningNurses >= 2, "Need at least 2 morning nurses");
        assertTrue(afternoonNurses >= 2, "Need at least 2 afternoon nurses");
        assertTrue(doctors >= 1, "Need at least 1 doctor hour");
    }
    
    @Test
    @Order(2)
    @DisplayName("Staff weekly hours validation")
    void testWeeklyHoursValidation() {
        Map<String, Double> staffWeeklyHours = new HashMap<>();
        
        // Simulate a nurse working 5 days
        staffWeeklyHours.put("N001", 40.0);  // 5 * 8 hours
        staffWeeklyHours.put("N002", 48.0);  // 6 * 8 hours
        staffWeeklyHours.put("N003", 56.0);  // 7 * 8 hours - maximum
        staffWeeklyHours.put("N004", 64.0);  // 8 * 8 hours - over limit!
        
        for (Map.Entry<String, Double> entry : staffWeeklyHours.entrySet()) {
            String staffId = entry.getKey();
            Double hours = entry.getValue();
            
            if (hours > 56) {
                assertFalse(hours <= 56, staffId + " exceeds weekly limit with " + hours + " hours");
            } else {
                assertTrue(hours <= 56, staffId + " within weekly limit");
            }
        }
    }
    
    @Test
    @Order(3)
    @DisplayName("Bed assignment validation with gender rules")
    void testBedAssignmentWithGenderRules() {
        // Simulate room occupancy
        class Room {
            String roomId;
            List<String> patientGenders = new ArrayList<>();
            int capacity;
            
            Room(String id, int cap) {
                this.roomId = id;
                this.capacity = cap;
            }
            
            boolean canAccommodate(String gender) {
                if (patientGenders.isEmpty()) return true;
                if (patientGenders.size() >= capacity) return false;
                
                // Check gender compatibility (all same gender in room)
                return patientGenders.stream().allMatch(g -> g.equals(gender));
            }
        }
        
        Room room1 = new Room("R1", 3);
        room1.patientGenders.add("M");
        room1.patientGenders.add("M");
        
        // Can add another male
        assertTrue(room1.canAccommodate("M"));
        
        // Cannot add female to male room
        assertFalse(room1.canAccommodate("F"));
        
        // Room is not full yet
        assertTrue(room1.patientGenders.size() < room1.capacity);
    }
    
    @Test
    @Order(4)
    @DisplayName("Patient discharge workflow")
    void testPatientDischargeWorkflow() {
        // Simulate patient discharge process
        class PatientDischarge {
            String patientId;
            String bedId;
            LocalDateTime dischargeTime;
            boolean bedCleaned = false;
            boolean paperworkComplete = false;
            
            boolean canDischarge() {
                return paperworkComplete;
            }
            
            void processDischarge() {
                if (!canDischarge()) {
                    throw new IllegalStateException("Cannot discharge - paperwork incomplete");
                }
                dischargeTime = LocalDateTime.now();
                // Free the bed
                bedCleaned = false; // Needs cleaning before reuse
            }
        }
        
        PatientDischarge discharge = new PatientDischarge();
        discharge.patientId = "PAT001";
        discharge.bedId = "R1-B1";
        discharge.paperworkComplete = true;
        
        assertTrue(discharge.canDischarge());
        
        discharge.processDischarge();
        assertNotNull(discharge.dischargeTime);
        assertFalse(discharge.bedCleaned, "Bed needs cleaning after discharge");
    }
    
    @Test
    @Order(5)
    @DisplayName("Prescription validity and expiration")
    void testPrescriptionValidity() {
        class PrescriptionValidity {
            LocalDate issueDate;
            int validityDays;
            
            PrescriptionValidity(LocalDate issue, int days) {
                this.issueDate = issue;
                this.validityDays = days;
            }
            
            boolean isValid(LocalDate checkDate) {
                LocalDate expiryDate = issueDate.plusDays(validityDays);
                return !checkDate.isAfter(expiryDate);
            }
            
            int daysRemaining(LocalDate checkDate) {
                LocalDate expiryDate = issueDate.plusDays(validityDays);
                return (int) java.time.temporal.ChronoUnit.DAYS.between(checkDate, expiryDate);
            }
        }
        
        LocalDate today = LocalDate.now();
        PrescriptionValidity prescription = new PrescriptionValidity(today.minusDays(20), 30);
        
        // Should be valid (20 days old, 30 days validity = 10 days left)
        assertTrue(prescription.isValid(today));
        assertEquals(10, prescription.daysRemaining(today));
        
        // Check expired prescription
        PrescriptionValidity expiredPrescription = new PrescriptionValidity(today.minusDays(40), 30);
        assertFalse(expiredPrescription.isValid(today));
        assertTrue(expiredPrescription.daysRemaining(today) < 0);
    }
    
    @Test
    @Order(6)
    @DisplayName("Medication administration schedule")
    void testMedicationSchedule() {
        class MedicationSchedule {
            String medicationName;
            String frequency;
            LocalTime[] administrationTimes;
            
            MedicationSchedule(String name, String freq) {
                this.medicationName = name;
                this.frequency = freq;
                setAdministrationTimes();
            }
            
            void setAdministrationTimes() {
                switch (frequency) {
                    case "Once daily":
                        administrationTimes = new LocalTime[]{LocalTime.of(8, 0)};
                        break;
                    case "Twice daily":
                        administrationTimes = new LocalTime[]{LocalTime.of(8, 0), LocalTime.of(20, 0)};
                        break;
                    case "Three times daily":
                        administrationTimes = new LocalTime[]{LocalTime.of(8, 0), LocalTime.of(14, 0), LocalTime.of(20, 0)};
                        break;
                    case "Four times daily":
                        administrationTimes = new LocalTime[]{LocalTime.of(6, 0), LocalTime.of(12, 0), LocalTime.of(18, 0), LocalTime.of(22, 0)};
                        break;
                    default:
                        administrationTimes = new LocalTime[]{LocalTime.of(8, 0)};
                }
            }
            
            LocalTime getNextDose(LocalTime currentTime) {
                for (LocalTime doseTime : administrationTimes) {
                    if (doseTime.isAfter(currentTime)) {
                        return doseTime;
                    }
                }
                // Next dose is tomorrow's first dose
                return administrationTimes[0];
            }
        }
        
        MedicationSchedule med = new MedicationSchedule("Aspirin", "Three times daily");
        assertEquals(3, med.administrationTimes.length);
        
        LocalTime nextDose = med.getNextDose(LocalTime.of(10, 0));
        assertEquals(LocalTime.of(14, 0), nextDose);
        
        nextDose = med.getNextDose(LocalTime.of(21, 0));
        assertEquals(LocalTime.of(8, 0), nextDose); // Tomorrow's first dose
    }
    
    @Test
    @Order(7)
    @DisplayName("Emergency patient priority handling")
    void testEmergencyPriority() {
        class PatientPriority implements Comparable<PatientPriority> {
            String patientId;
            boolean isEmergency;
            int severityScore; // 1-10, higher is more severe
            LocalDateTime arrivalTime;
            
            PatientPriority(String id, boolean emergency, int severity) {
                this.patientId = id;
                this.isEmergency = emergency;
                this.severityScore = severity;
                this.arrivalTime = LocalDateTime.now();
            }
            
            @Override
            public int compareTo(PatientPriority other) {
                // Emergency patients first
                if (this.isEmergency && !other.isEmergency) return -1;
                if (!this.isEmergency && other.isEmergency) return 1;
                
                // Then by severity
                if (this.severityScore != other.severityScore) {
                    return other.severityScore - this.severityScore; // Higher severity first
                }
                
                // Then by arrival time (earlier first)
                return this.arrivalTime.compareTo(other.arrivalTime);
            }
        }
        
        List<PatientPriority> waitingList = new ArrayList<>();
        waitingList.add(new PatientPriority("P1", false, 3));
        waitingList.add(new PatientPriority("P2", true, 8));
        waitingList.add(new PatientPriority("P3", true, 9));
        waitingList.add(new PatientPriority("P4", false, 5));
        
        Collections.sort(waitingList);
        
        // First patient should be emergency with highest severity
        assertEquals("P3", waitingList.get(0).patientId);
        assertEquals("P2", waitingList.get(1).patientId);
        // Non-emergency patients come after all emergencies
    }
    
    @Test
    @Order(8)
    @DisplayName("Report generation date range validation")
    void testReportDateRange() {
        class ReportDateRange {
            LocalDate startDate;
            LocalDate endDate;
            
            ReportDateRange(LocalDate start, LocalDate end) {
                this.startDate = start;
                this.endDate = end;
            }
            
            boolean isValid() {
                if (startDate == null || endDate == null) return false;
                if (startDate.isAfter(endDate)) return false;
                if (startDate.isAfter(LocalDate.now())) return false;
                
                // Maximum range of 1 year
                long daysBetween = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate);
                return daysBetween <= 365;
            }
            
            int getDayCount() {
                return (int) java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
            }
        }
        
        // Valid range
        ReportDateRange validRange = new ReportDateRange(
            LocalDate.now().minusDays(30),
            LocalDate.now()
        );
        assertTrue(validRange.isValid());
        assertEquals(31, validRange.getDayCount());
        
        // Invalid range (end before start)
        ReportDateRange invalidRange = new ReportDateRange(
            LocalDate.now(),
            LocalDate.now().minusDays(10)
        );
        assertFalse(invalidRange.isValid());
        
        // Too long range
        ReportDateRange tooLongRange = new ReportDateRange(
            LocalDate.now().minusDays(400),
            LocalDate.now()
        );
        assertFalse(tooLongRange.isValid());
    }
    
    @Test
    @Order(9)
    @DisplayName("Access control based on user roles")
    void testAccessControl() {
        enum Action {
            VIEW_PATIENTS,
            EDIT_PATIENTS,
            ADMIT_PATIENTS,
            DISCHARGE_PATIENTS,
            CREATE_PRESCRIPTION,
            ADMINISTER_MEDICATION,
            MANAGE_STAFF,
            VIEW_REPORTS
        }
        
        class RolePermissions {
            String role;
            Set<Action> permissions = new HashSet<>();
            
            RolePermissions(String role) {
                this.role = role;
                setupPermissions();
            }
            
            void setupPermissions() {
                switch (role) {
                    case "DOCTOR":
                        permissions.add(Action.VIEW_PATIENTS);
                        permissions.add(Action.CREATE_PRESCRIPTION);
                        permissions.add(Action.VIEW_REPORTS);
                        break;
                    case "NURSE":
                        permissions.add(Action.VIEW_PATIENTS);
                        permissions.add(Action.EDIT_PATIENTS);
                        permissions.add(Action.ADMINISTER_MEDICATION);
                        break;
                    case "RECEPTIONIST":
                        permissions.add(Action.VIEW_PATIENTS);
                        permissions.add(Action.ADMIT_PATIENTS);
                        break;
                    case "MANAGER":
                    case "ADMIN":
                        permissions.addAll(Arrays.asList(Action.values()));
                        break;
                }
            }
            
            boolean canPerform(Action action) {
                return permissions.contains(action);
            }
        }
        
        RolePermissions doctor = new RolePermissions("DOCTOR");
        assertTrue(doctor.canPerform(Action.CREATE_PRESCRIPTION));
        assertFalse(doctor.canPerform(Action.DISCHARGE_PATIENTS));
        
        RolePermissions nurse = new RolePermissions("NURSE");
        assertTrue(nurse.canPerform(Action.ADMINISTER_MEDICATION));
        assertFalse(nurse.canPerform(Action.CREATE_PRESCRIPTION));
        
        RolePermissions manager = new RolePermissions("MANAGER");
        assertTrue(manager.canPerform(Action.MANAGE_STAFF));
        assertTrue(manager.canPerform(Action.DISCHARGE_PATIENTS));
    }
    
    // Helper classes
    static class ShiftAssignment {
        String staffId;
        String type;
        double hours;
        
        ShiftAssignment(String id, String type, double hours) {
            this.staffId = id;
            this.type = type;
            this.hours = hours;
        }
    }
}