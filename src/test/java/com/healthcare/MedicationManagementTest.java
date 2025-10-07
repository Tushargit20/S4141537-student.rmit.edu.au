package com.healthcare;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import com.rmit.healthcare.MainApp.MedicationTask;
import com.rmit.healthcare.MainApp.MedicationLog;
import java.time.LocalTime;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MedicationManagementTest {

    private MedicationTask medicationTask;
    private MedicationLog medicationLog;

    @BeforeEach
    void setUp() {
        medicationTask = new MedicationTask();
        medicationLog = new MedicationLog();
    }

    @Test
    @Order(1)
    @DisplayName("MedicationTask should store all required fields correctly")
    void testMedicationTaskFields() {
        medicationTask.setMedicineId("MED001");
        medicationTask.setMedicineName("Paracetamol");
        medicationTask.setDosage("500mg");
        medicationTask.setRoute("Oral");
        medicationTask.setScheduledTime("08:00");
        medicationTask.setPatientId("PAT001");
        medicationTask.setPatientName("John Doe");
        medicationTask.setBedId("R1-B2");
        medicationTask.setPrescriptionId("PRESC001");

        assertEquals("MED001", medicationTask.getMedicineId());
        assertEquals("Paracetamol", medicationTask.getMedicineName());
        assertEquals("500mg", medicationTask.getDosage());
        assertEquals("Oral", medicationTask.getRoute());
        assertEquals("08:00", medicationTask.getScheduledTime());
        assertEquals("PAT001", medicationTask.getPatientId());
        assertEquals("John Doe", medicationTask.getPatientName());
        assertEquals("R1-B2", medicationTask.getBedId());
        assertEquals("PRESC001", medicationTask.getPrescriptionId());
    }

    @Test
    @Order(2)
    @DisplayName("MedicationLog should store administration details")
    void testMedicationLog() {
        medicationLog.setAdministeredTime("08:15");
        medicationLog.setPatientName("Jane Smith");
        medicationLog.setMedicineName("Ibuprofen");
        medicationLog.setStatus("Administered");

        assertEquals("08:15", medicationLog.getAdministeredTime());
        assertEquals("Jane Smith", medicationLog.getPatientName());
        assertEquals("Ibuprofen", medicationLog.getMedicineName());
        assertEquals("Administered", medicationLog.getStatus());
    }

    @Test
    @Order(3)
    @DisplayName("Should validate nurse morning shift hours correctly")
    void testMorningShiftValidation() {
        // Morning shift: 8:00 AM - 4:00 PM
        assertTrue(isWithinShift(LocalTime.of(8, 0)));   // Start of morning shift
        assertTrue(isWithinShift(LocalTime.of(10, 30)));  // Mid-morning
        assertTrue(isWithinShift(LocalTime.of(15, 59)));  // End of morning shift
        
        assertFalse(isWithinShift(LocalTime.of(7, 59))); // Before morning shift
        assertFalse(isWithinShift(LocalTime.of(16, 1)));  // Just after morning shift (no overlap)
    }

    @Test
    @Order(4)
    @DisplayName("Should validate nurse afternoon shift hours correctly")
    void testAfternoonShiftValidation() {
        // Afternoon shift: 2:00 PM - 10:00 PM
        assertTrue(isWithinShift(LocalTime.of(14, 0)));   // Start of afternoon shift
        assertTrue(isWithinShift(LocalTime.of(18, 30)));  // Evening
        assertTrue(isWithinShift(LocalTime.of(21, 59)));  // End of afternoon shift
        
        assertFalse(isWithinShift(LocalTime.of(22, 1))); // After afternoon shift
        assertFalse(isWithinShift(LocalTime.of(1, 0)));  // Night time
    }

    @Test
    @Order(5)
    @DisplayName("Should detect shift overlap correctly")
    void testShiftOverlap() {
        // Between 2:00 PM and 4:00 PM, both shifts overlap
        LocalTime overlapStart = LocalTime.of(14, 0);
        LocalTime overlapEnd = LocalTime.of(15, 59);
        
        assertTrue(isWithinShift(overlapStart));
        assertTrue(isWithinShift(overlapEnd));
        assertTrue(isWithinShift(LocalTime.of(15, 0)));
    }

    @Test
    @Order(6)
    @DisplayName("MedicationTask should handle different route types")
    void testMedicationRoutes() {
        String[] routes = {"Oral", "IV", "IM", "Topical"};
        
        for (String route : routes) {
            medicationTask.setRoute(route);
            assertEquals(route, medicationTask.getRoute());
        }
    }

    @Test
    @Order(7)
    @DisplayName("MedicationTask should handle multiple scheduled times")
    void testMultipleScheduledTimes() {
        String[] times = {"08:00", "14:00", "20:00"};
        
        for (String time : times) {
            MedicationTask task = new MedicationTask();
            task.setScheduledTime(time);
            assertEquals(time, task.getScheduledTime());
            assertTrue(time.matches("\\d{2}:\\d{2}"));
        }
    }

    @Test
    @Order(8)
    @DisplayName("MedicationTask should handle unassigned beds")
    void testUnassignedBedHandling() {
        medicationTask.setBedId("Unassigned");
        assertEquals("Unassigned", medicationTask.getBedId());
        
        medicationTask.setBedId(null);
        assertNull(medicationTask.getBedId());
    }

    @Test
    @Order(9)
    @DisplayName("MedicationLog status should reflect different states")
    void testMedicationLogStatus() {
        // Test administered status
        medicationLog.setStatus("Administered");
        assertEquals("Administered", medicationLog.getStatus());
        
        // Test skipped status
        medicationLog.setStatus("Skipped");
        assertEquals("Skipped", medicationLog.getStatus());
        
        // Test pending status
        medicationLog.setStatus("Pending");
        assertEquals("Pending", medicationLog.getStatus());
    }

    @Test
    @Order(10)
    @DisplayName("Should validate doctor hour correctly")
    void testDoctorHourValidation() {
        // Doctor hour: 10:00 AM - 11:00 AM
        LocalTime doctorStart = LocalTime.of(10, 0);
        LocalTime doctorEnd = LocalTime.of(11, 0);
        
        assertTrue(isWithinDoctorHour(LocalTime.of(10, 0)));   // Start
        assertTrue(isWithinDoctorHour(LocalTime.of(10, 30)));  // Middle
        assertFalse(isWithinDoctorHour(LocalTime.of(11, 0))); // End (exclusive)
        
        assertFalse(isWithinDoctorHour(LocalTime.of(9, 59)));  // Before
        assertFalse(isWithinDoctorHour(LocalTime.of(11, 1)));  // After
    }

    @Test
    @Order(11)
    @DisplayName("MedicationTask should handle empty or null patient names")
    void testPatientNameHandling() {
        medicationTask.setPatientName(null);
        assertNull(medicationTask.getPatientName());
        
        medicationTask.setPatientName("");
        assertEquals("", medicationTask.getPatientName());
        
        medicationTask.setPatientName("John Doe");
        assertEquals("John Doe", medicationTask.getPatientName());
    }

    @Test
    @Order(12)
    @DisplayName("Should format medication time correctly")
    void testTimeFormatting() {
        String[] validTimes = {"08:00", "14:30", "20:15", "00:00", "23:59"};
        
        for (String time : validTimes) {
            assertTrue(time.matches("\\d{2}:\\d{2}"), 
                "Time " + time + " should match HH:mm format");
        }
        
        String[] invalidTimes = {"8:00", "14:5", "25:00", "12:60", "abc"};
        
        for (String time : invalidTimes) {
            assertFalse(time.matches("\\d{2}:\\d{2}"), 
                "Time " + time + " should not match HH:mm format");
        }
    }

    // Helper method to check nurse shift
    private boolean isWithinShift(LocalTime time) {
        LocalTime morningStart = LocalTime.of(8, 0);
        LocalTime morningEnd = LocalTime.of(16, 0);
        LocalTime afternoonStart = LocalTime.of(14, 0);
        LocalTime afternoonEnd = LocalTime.of(22, 0);
        
        return (time.compareTo(morningStart) >= 0 && time.isBefore(morningEnd)) ||
               (time.compareTo(afternoonStart) >= 0 && time.isBefore(afternoonEnd));
    }

    // Helper method to check doctor hour
    private boolean isWithinDoctorHour(LocalTime time) {
        LocalTime start = LocalTime.of(10, 0);
        LocalTime end = LocalTime.of(11, 0);
        return time.compareTo(start) >= 0 && time.isBefore(end);
    }
}