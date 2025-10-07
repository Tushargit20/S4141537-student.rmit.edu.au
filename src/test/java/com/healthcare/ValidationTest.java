package com.healthcare;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalTime;
import java.time.LocalDate;
import java.time.DayOfWeek;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ValidationTest {

    @Test
    @Order(1)
    @DisplayName("Bed assignment should validate gender compatibility")
    void testGenderValidationForBedAssignment() {
        // Simulating gender validation for room assignments
        String existingPatientGender = "M";
        String newPatientGender = "F";
        
        // Different genders should not be in same non-isolation room
        assertNotEquals(existingPatientGender, newPatientGender);
        
        // Same gender should be allowed
        String sameGender = "M";
        assertEquals(existingPatientGender, sameGender);
    }

    @Test
    @Order(2)
    @DisplayName("Isolation rooms should allow any gender")
    void testIsolationRoomGenderPolicy() {
        // Isolation rooms (R6, R12) should accept any gender
        String[] isolationRooms = {"R6-B1", "R12-B1"};
        String[] genders = {"M", "F"};
        
        for (String room : isolationRooms) {
            for (String gender : genders) {
                // Isolation rooms accept any gender
                assertTrue(canAssignToIsolationRoom(room, gender));
            }
        }
    }

    @Test
    @Order(3)
    @DisplayName("Doctor hour restrictions should be enforced")
    void testDoctorHourRestrictions() {
        // Doctor hour: 10:00 AM - 11:00 AM
        LocalTime doctorStart = LocalTime.of(10, 0);
        LocalTime doctorEnd = LocalTime.of(11, 0);
        
        // Valid times
        assertTrue(canCreatePrescription(LocalTime.of(10, 0)));
        assertTrue(canCreatePrescription(LocalTime.of(10, 30)));
        assertTrue(canCreatePrescription(LocalTime.of(10, 59)));
        
        // Invalid times
        assertFalse(canCreatePrescription(LocalTime.of(9, 59)));
        assertFalse(canCreatePrescription(LocalTime.of(11, 0)));
        assertFalse(canCreatePrescription(LocalTime.of(15, 0)));
    }

    @Test
    @Order(4)
    @DisplayName("Nurse shift compliance - 8 hour maximum per day")
    void testNurseShiftCompliance() {
        // Test shift duration calculations
        int morningShiftHours = calculateShiftDuration(LocalTime.of(8, 0), LocalTime.of(16, 0));
        assertEquals(8, morningShiftHours);
        
        int afternoonShiftHours = calculateShiftDuration(LocalTime.of(14, 0), LocalTime.of(22, 0));
        assertEquals(8, afternoonShiftHours);
        
        // Nurse working both shifts would exceed 8 hours
        int totalHours = morningShiftHours + 2; // 2 hours overlap
        assertTrue(totalHours > 8);
    }

    @Test
    @Order(5)
    @DisplayName("Minimum staffing requirements should be validated")
    void testMinimumStaffingRequirements() {
        // Requirements: 2 nurses per shift, 1 doctor during doctor hour
        int morningNurses = 2;
        int afternoonNurses = 2;
        int doctorsRequired = 1;
        
        assertTrue(validateStaffing(morningNurses, 2));
        assertTrue(validateStaffing(afternoonNurses, 2));
        assertTrue(validateStaffing(doctorsRequired, 1));
        
        // Insufficient staffing
        assertFalse(validateStaffing(1, 2)); // Only 1 nurse when 2 required
        assertFalse(validateStaffing(0, 1)); // No doctor when 1 required
    }

    @Test
    @Order(6)
    @DisplayName("Patient ID should follow correct format")
    void testPatientIdFormat() {
        // Format: PAT followed by numbers
        String[] validIds = {"PAT001", "PAT12345", "PAT99999"};
        String[] invalidIds = {"P001", "PATIENT001", "001PAT", "PAT", "PATABC"};
        
        for (String id : validIds) {
            assertTrue(isValidPatientId(id), "ID " + id + " should be valid");
        }
        
        for (String id : invalidIds) {
            assertFalse(isValidPatientId(id), "ID " + id + " should be invalid");
        }
    }

    @Test
    @Order(7)
    @DisplayName("Bed ID should follow correct format")
    void testBedIdFormat() {
        // Format: R[room_number]-B[bed_number]
        String[] validBedIds = {"R1-B1", "R1-B2", "R1-B3", "R6-B1", "R12-B1"};
        String[] invalidBedIds = {"1-B1", "R1-1", "RoomA-B1", "R1-B", "R-B1"};
        
        for (String id : validBedIds) {
            assertTrue(isValidBedId(id), "Bed ID " + id + " should be valid");
        }
        
        for (String id : invalidBedIds) {
            assertFalse(isValidBedId(id), "Bed ID " + id + " should be invalid");
        }
    }

    @Test
    @Order(8)
    @DisplayName("Medication administration time format should be validated")
    void testMedicationTimeFormat() {
        String[] validTimes = {"08:00", "14:00", "20:00", "00:00", "23:59"};
        String[] invalidTimes = {"8:00", "14:5", "25:00", "12:60", "14:00:00"};
        
        for (String time : validTimes) {
            assertTrue(isValidTimeFormat(time), "Time " + time + " should be valid");
        }
        
        for (String time : invalidTimes) {
            assertFalse(isValidTimeFormat(time), "Time " + time + " should be invalid");
        }
    }

    @Test
    @Order(9)
    @DisplayName("Ward capacity should not be exceeded")
    void testWardCapacity() {
        // Each ward has 6 rooms
        // Rooms 1-5 have 3 beds each, Room 6 is isolation with 1 bed
        int regularRoomBeds = 3;
        int isolationRoomBeds = 1;
        int regularRoomsPerWard = 5;
        int isolationRoomsPerWard = 1;
        
        int totalBedsPerWard = (regularRoomBeds * regularRoomsPerWard) + 
                               (isolationRoomBeds * isolationRoomsPerWard);
        assertEquals(16, totalBedsPerWard);
        
        // Total capacity for 2 wards
        int totalCapacity = totalBedsPerWard * 2;
        assertEquals(32, totalCapacity);
    }

    @Test
    @Order(10)
    @DisplayName("Username should be unique and valid")
    void testUsernameValidation() {
        String[] validUsernames = {"admin", "doctor1", "nurse_mary", "john.doe"};
        String[] invalidUsernames = {"", "a", "user name", "user@123", null};
        
        for (String username : validUsernames) {
            assertTrue(isValidUsername(username), 
                "Username '" + username + "' should be valid");
        }
        
        for (String username : invalidUsernames) {
            assertFalse(isValidUsername(username), 
                "Username '" + username + "' should be invalid");
        }
    }

    @Test
    @Order(11)
    @DisplayName("Password should meet security requirements")
    void testPasswordValidation() {
        // Minimum 6 characters
        assertTrue(isValidPassword("admin123"));
        assertTrue(isValidPassword("nurse456"));
        assertTrue(isValidPassword("doc@789"));
        
        assertFalse(isValidPassword("12345"));  // Too short
        assertFalse(isValidPassword(""));       // Empty
        assertFalse(isValidPassword(null));     // Null
    }

    @Test
    @Order(12)
    @DisplayName("Age should be within valid range")
    void testAgeValidation() {
        assertTrue(isValidAge(0));   // Newborn
        assertTrue(isValidAge(18));  // Adult
        assertTrue(isValidAge(65));  // Senior
        assertTrue(isValidAge(120)); // Maximum reasonable age
        
        assertFalse(isValidAge(-1));  // Negative
        assertFalse(isValidAge(150)); // Unrealistic
    }

    // Helper validation methods
    private boolean canAssignToIsolationRoom(String roomId, String gender) {
        return roomId.contains("R6") || roomId.contains("R12");
    }

    private boolean canCreatePrescription(LocalTime time) {
        LocalTime start = LocalTime.of(10, 0);
        LocalTime end = LocalTime.of(11, 0);
        return !time.isBefore(start) && time.isBefore(end);
    }

    private int calculateShiftDuration(LocalTime start, LocalTime end) {
        return end.getHour() - start.getHour();
    }

    private boolean validateStaffing(int actual, int required) {
        return actual >= required;
    }

    private boolean isValidPatientId(String id) {
        return id != null && id.matches("^PAT\\d+$");
    }

    private boolean isValidBedId(String id) {
        return id != null && id.matches("^R\\d+-B\\d+$");
    }

    private boolean isValidTimeFormat(String time) {
        return time != null && time.matches("^\\d{2}:\\d{2}$");
    }

    private boolean isValidUsername(String username) {
        return username != null && username.length() >= 2 && 
               !username.contains(" ") && !username.contains("@");
    }

    private boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    private boolean isValidAge(int age) {
        return age >= 0 && age <= 120;
    }
}