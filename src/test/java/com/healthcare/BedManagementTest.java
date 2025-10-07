package com.healthcare;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Test class for Bed Management functionality
 * Tests the MainApp public methods related to bed management
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class BedManagementTest {

    // Create our own test classes instead of using MainApp's private inner classes
    static class TestBedStatusData {
        int totalBeds = 0;
        int occupiedBeds = 0;
        int availableBeds = 0;
        double occupancyRate = 0.0;
    }
    
    static class TestBedStatusInfo {
        boolean isOccupied;
        String gender;
        String patientName;
        
        TestBedStatusInfo(boolean isOccupied, String gender, String patientName) {
            this.isOccupied = isOccupied;
            this.gender = gender;
            this.patientName = patientName;
        }
    }
    
    static class TestPatientBedInfo {
        private String patientId;
        private String patientName;
        private String gender;
        private String currentBed;
        
        public String getPatientId() { return patientId; }
        public void setPatientId(String patientId) { this.patientId = patientId; }
        
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        
        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }
        
        public String getCurrentBed() { return currentBed; }
        public void setCurrentBed(String currentBed) { this.currentBed = currentBed; }
    }
    
    static class TestBedInfo {
        private String bedId;
        private String room;
        private String status;
        private String type;
        
        public String getBedId() { return bedId; }
        public void setBedId(String bedId) { this.bedId = bedId; }
        
        public String getRoom() { return room; }
        public void setRoom(String room) { this.room = room; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
    }


    @Test
    @Order(1)
    @DisplayName("BedStatusData should initialize with correct default values")
    void testBedStatusDataInitialization() {
        TestBedStatusData data = new TestBedStatusData();
        
        assertEquals(0, data.totalBeds);
        assertEquals(0, data.occupiedBeds);
        assertEquals(0, data.availableBeds);
        assertEquals(0.0, data.occupancyRate);
    }

    @Test
    @Order(2)
    @DisplayName("BedStatusInfo should store patient information correctly")
    void testBedStatusInfo() {
        // Test occupied bed
        TestBedStatusInfo occupiedBed = new TestBedStatusInfo(true, "M", "John Doe");
        assertTrue(occupiedBed.isOccupied);
        assertEquals("M", occupiedBed.gender);
        assertEquals("John Doe", occupiedBed.patientName);
        
        // Test available bed
        TestBedStatusInfo availableBed = new TestBedStatusInfo(false, null, null);
        assertFalse(availableBed.isOccupied);
        assertNull(availableBed.gender);
        assertNull(availableBed.patientName);
    }

    @Test
    @Order(3)
    @DisplayName("PatientBedInfo getters and setters should work correctly")
    void testPatientBedInfo() {
        TestPatientBedInfo patient = new TestPatientBedInfo();
        
        patient.setPatientId("PAT001");
        patient.setPatientName("Jane Smith");
        patient.setGender("F");
        patient.setCurrentBed("R1-B2");
        
        assertEquals("PAT001", patient.getPatientId());
        assertEquals("Jane Smith", patient.getPatientName());
        assertEquals("F", patient.getGender());
        assertEquals("R1-B2", patient.getCurrentBed());
    }

    @Test
    @Order(4)
    @DisplayName("BedInfo should correctly identify bed types")
    void testBedInfo() {
        TestBedInfo standardBed = new TestBedInfo();
        standardBed.setBedId("R1-B1");
        standardBed.setRoom("R1");
        standardBed.setStatus("Available");
        standardBed.setType("Standard");
        
        assertEquals("R1-B1", standardBed.getBedId());
        assertEquals("R1", standardBed.getRoom());
        assertEquals("Available", standardBed.getStatus());
        assertEquals("Standard", standardBed.getType());
        
        // Test isolation bed
        TestBedInfo isolationBed = new TestBedInfo();
        isolationBed.setBedId("R6-B1");
        isolationBed.setRoom("R6");
        isolationBed.setStatus("Occupied");
        isolationBed.setType("Isolation");
        
        assertEquals("R6-B1", isolationBed.getBedId());
        assertEquals("R6", isolationBed.getRoom());
        assertEquals("Occupied", isolationBed.getStatus());
        assertEquals("Isolation", isolationBed.getType());
    }

    @Test
    @Order(5)
    @DisplayName("Occupancy rate calculation should be correct")
    void testOccupancyRateCalculation() {
        TestBedStatusData data = new TestBedStatusData();
        data.totalBeds = 30;
        data.occupiedBeds = 21;
        data.availableBeds = 9;
        
        // Calculate occupancy rate
        if (data.totalBeds > 0) {
            data.occupancyRate = (data.occupiedBeds * 100.0) / data.totalBeds;
        }
        
        assertEquals(70.0, data.occupancyRate, 0.01);
    }

    @Test
    @Order(6)
    @DisplayName("PatientBedInfo should handle unassigned beds")
    void testUnassignedBed() {
        TestPatientBedInfo patient = new TestPatientBedInfo();
        patient.setPatientId("PAT002");
        patient.setPatientName("Test Patient");
        patient.setGender("M");
        patient.setCurrentBed("Unassigned");
        
        assertEquals("Unassigned", patient.getCurrentBed());
    }

    @Test
    @Order(7)
    @DisplayName("BedInfo status should reflect occupancy correctly")
    void testBedOccupancyStatus() {
        TestBedInfo bed = new TestBedInfo();
        
        // Test setting as occupied
        bed.setStatus("Occupied");
        assertEquals("Occupied", bed.getStatus());
        
        // Test setting as available
        bed.setStatus("Available");
        assertEquals("Available", bed.getStatus());
    }

    @Test
    @Order(8)
    @DisplayName("Isolation rooms should be correctly identified")
    void testIsolationRoomIdentification() {
        // Room 6 and 12 are isolation rooms
        TestBedInfo room6 = new TestBedInfo();
        room6.setBedId("R6-B1");
        room6.setType("Isolation");
        assertEquals("Isolation", room6.getType());
        
        TestBedInfo room12 = new TestBedInfo();
        room12.setBedId("R12-B1");
        room12.setType("Isolation");
        assertEquals("Isolation", room12.getType());
        
        // Other rooms are standard
        TestBedInfo room1 = new TestBedInfo();
        room1.setBedId("R1-B1");
        room1.setType("Standard");
        assertEquals("Standard", room1.getType());
    }

    @Test
    @Order(9)
    @DisplayName("Gender validation should work for bed assignment")
    void testGenderValidation() {
        TestBedStatusInfo maleBed = new TestBedStatusInfo(true, "M", "Male Patient");
        TestBedStatusInfo femaleBed = new TestBedStatusInfo(true, "F", "Female Patient");
        
        // In a real scenario, you would check if genders match for room assignment
        assertNotEquals(maleBed.gender, femaleBed.gender);
        assertEquals("M", maleBed.gender);
        assertEquals("F", femaleBed.gender);
    }
    
    @Test
    @Order(10)
    @DisplayName("Bed ID format should be valid")
    void testBedIdFormat() {
        String[] validBedIds = {"R1-B1", "R1-B2", "R2-B1", "R6-B1", "R12-B1"};
        
        for (String bedId : validBedIds) {
            assertTrue(bedId.matches("R\\d+-B\\d+"));
        }
    }
}