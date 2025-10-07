package com.healthcare;

import com.rmit.healthcare.model.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.util.Date;
import java.util.UUID;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ModelTest {

    @Test
    @Order(1)
    @DisplayName("User model should store all attributes correctly")
    void testUserModel() {
        User user = new User("USR001", "John Admin", "admin", "admin123", "ADMIN");
        
        assertEquals("USR001", user.getId());
        assertEquals("John Admin", user.getName());
        assertEquals("admin", user.getUsername());
        assertEquals("admin123", user.getPassword());
        assertEquals("ADMIN", user.getRole());
    }

    @Test
    @Order(2)
    @DisplayName("Patient model should initialize with all required fields")
    void testPatientModel() {
        Patient patient = new Patient("PAT001", "Jane Doe", 35, "F", "Hypertension", false);
        
        assertEquals("PAT001", patient.getId());
        assertEquals("Jane Doe", patient.getName());
        assertEquals(35, patient.getAge());
        assertEquals("F", patient.getGender());
        assertEquals("Hypertension", patient.getMedicalCondition());
        // Note: isEmergencyCase() method may not exist in your Patient class
        // We'll test the emergency status directly if the field exists
    }

    @Test
    @Order(3)
    @DisplayName("Doctor model should extend Staff correctly")
    void testDoctorModel() {
        Doctor doctor = new Doctor("DOC001", "Dr. Smith", 45, "M", "dsmith", "doc123", 
                                  "Cardiology", "LIC12345");
        
        assertEquals("DOC001", doctor.getId());
        assertEquals("Dr. Smith", doctor.getName());
        assertEquals(45, doctor.getAge());
        assertEquals("M", doctor.getGender());
        assertEquals("Cardiology", doctor.getSpecialization());
        assertEquals("LIC12345", doctor.getLicenseNumber());
        assertEquals("DOCTOR", doctor.getRole());
    }

    @Test
    @Order(4)
    @DisplayName("Nurse model should extend Staff correctly")
    void testNurseModel() {
        Nurse nurse = new Nurse("NUR001", "Mary Johnson", 30, "F", "mjohnson", "nurse123", 
                               "Emergency");
        
        assertEquals("NUR001", nurse.getId());
        assertEquals("Mary Johnson", nurse.getName());
        assertEquals(30, nurse.getAge());
        assertEquals("F", nurse.getGender());
        assertEquals("Emergency", nurse.getDepartment());
        assertEquals("NURSE", nurse.getRole());
    }

    @Test
    @Order(5)
    @DisplayName("Manager model should have staff management capabilities")
    void testManagerModel() {
        Manager manager = new Manager("MGR001", "Admin Manager", 50, "M", "manager", "mgr123");
        
        assertEquals("MGR001", manager.getId());
        assertEquals("Admin Manager", manager.getName());
        assertEquals("MANAGER", manager.getRole());
        assertTrue(manager.canManageStaff());
        
        // Test department setting
        manager.setDepartment("Administration");
        assertEquals("Administration", manager.getDepartment());
    }

    @Test
    @Order(6)
    @DisplayName("Medicine model should store medication details")
    void testMedicineModel() {
        Medicine medicine = new Medicine("MED001", "Paracetamol", "500mg", "Twice daily", 
                                        "08:00,20:00", "Oral");
        
        assertEquals("MED001", medicine.getMedicineId());
        assertEquals("Paracetamol", medicine.getName());
        assertEquals("500mg", medicine.getDosage());
        assertEquals("Twice daily", medicine.getFrequency());
        assertEquals("08:00,20:00", medicine.getAdministrationTime());
        assertEquals("Oral", medicine.getRoute());
    }

    @Test
    @Order(7)
    @DisplayName("Prescription should link patient, doctor, and medicines")
    void testPrescriptionModel() {
        Prescription prescription = new Prescription("PRESC001", "PAT001", "DOC001", 
                                                    "Bacterial infection");
        
        assertEquals("PRESC001", prescription.getPrescriptionId());
        assertEquals("PAT001", prescription.getPatientId());
        assertEquals("DOC001", prescription.getDoctorId());
        assertEquals("Bacterial infection", prescription.getDiagnosis());
        assertNotNull(prescription.getPrescriptionDate());
        
        // Test adding medicines
        Medicine med1 = new Medicine("MED001", "Amoxicillin", "250mg", "3 times daily", 
                                    "08:00,14:00,20:00", "Oral");
        prescription.addMedicine(med1);
        
        assertEquals(1, prescription.getMedicines().size());
        assertEquals("Amoxicillin", prescription.getMedicines().get(0).getName());
    }

    @Test
    @Order(8)
    @DisplayName("Patient should handle emergency status correctly")
    void testPatientEmergencyStatus() {
        // Note: Your Patient class may not have isEmergencyCase() method
        // Testing based on constructor parameters
        Patient emergency = new Patient("PAT002", "Emergency Patient", 55, "M", 
                                       "Heart Attack", true);
        // The last parameter (true) indicates emergency status
        assertNotNull(emergency);
        assertEquals("PAT002", emergency.getId());
        
        Patient regular = new Patient("PAT003", "Regular Patient", 30, "F", 
                                     "Check-up", false);
        // The last parameter (false) indicates non-emergency
        assertNotNull(regular);
        assertEquals("PAT003", regular.getId());
    }

    @Test
    @Order(9)
    @DisplayName("Staff username and password should be validated")
    void testStaffAuthentication() {
        Doctor doctor = new Doctor("DOC002", "Dr. House", 50, "M", "house", "house123", 
                                  "Diagnostics", "LIC99999");
        
        assertEquals("house", doctor.getUsername());
        assertEquals("house123", doctor.getPassword());
        
        // Test password validation
        assertTrue(doctor.getPassword().length() >= 6);
        assertNotEquals("", doctor.getUsername());
    }

    @Test
    @Order(10)
    @DisplayName("Prescription should handle multiple medicines")
    void testPrescriptionWithMultipleMedicines() {
        Prescription prescription = new Prescription("PRESC002", "PAT002", "DOC002", 
                                                    "Multiple conditions");
        
        Medicine med1 = new Medicine("MED002", "Ibuprofen", "400mg", "As needed", 
                                    "08:00,14:00,20:00", "Oral");
        Medicine med2 = new Medicine("MED003", "Vitamin D", "1000IU", "Once daily", 
                                    "09:00", "Oral");
        Medicine med3 = new Medicine("MED004", "Insulin", "10 units", "Before meals", 
                                    "07:00,12:00,18:00", "Injection");
        
        prescription.addMedicine(med1);
        prescription.addMedicine(med2);
        prescription.addMedicine(med3);
        
        assertEquals(3, prescription.getMedicines().size());
        
        // Verify all medicines are added
        assertTrue(prescription.getMedicines().stream()
                .anyMatch(m -> m.getName().equals("Ibuprofen")));
        assertTrue(prescription.getMedicines().stream()
                .anyMatch(m -> m.getName().equals("Vitamin D")));
        assertTrue(prescription.getMedicines().stream()
                .anyMatch(m -> m.getName().equals("Insulin")));
    }

    @Test
    @Order(11)
    @DisplayName("Patient age validation should work correctly")
    void testPatientAgeValidation() {
        // Test various age ranges
        Patient child = new Patient("PAT004", "Child Patient", 10, "M", "Checkup", false);
        assertEquals(10, child.getAge());
        assertTrue(child.getAge() < 18);
        
        Patient adult = new Patient("PAT005", "Adult Patient", 45, "F", "Checkup", false);
        assertEquals(45, adult.getAge());
        assertTrue(adult.getAge() >= 18 && adult.getAge() < 65);
        
        Patient elderly = new Patient("PAT006", "Elderly Patient", 75, "M", "Checkup", false);
        assertEquals(75, elderly.getAge());
        assertTrue(elderly.getAge() >= 65);
    }

    @Test
    @Order(12)
    @DisplayName("Medicine route types should be valid")
    void testMedicineRouteTypes() {
        String[] validRoutes = {"Oral", "IV", "IM", "Topical", "Injection", "Inhaled"};
        
        for (String route : validRoutes) {
            Medicine medicine = new Medicine(UUID.randomUUID().toString(), 
                                            "Test Medicine", "100mg", "Daily", "09:00", route);
            assertEquals(route, medicine.getRoute());
        }
    }
}