// ============= PatientDAO.java =============
package com.rmit.healthcare.dao;

import com.rmit.healthcare.model.Patient;
import java.sql.*;
import java.util.*;
import java.util.Date;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Data Access Object for Patient operations.
 * Design Decision: Handles all patient-related database operations.
 */
public class PatientDAO {
    private DatabaseConnection dbConnection;
    private static final Logger LOGGER = Logger.getLogger(PatientDAO.class.getName());
    
    public PatientDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    /**
     * Generates a unique medicare number
     */
    private String generateUniqueMedicareNumber() {
        // Generate based on timestamp and random number to ensure uniqueness
        long timestamp = System.currentTimeMillis();
        int random = (int)(Math.random() * 1000);
        return String.format("%010d", (timestamp / 100) % 10000000000L + random);
    }
    
    /**
     * Add a new patient to the database
     */
    public boolean addPatient(Patient patient) throws SQLException {
        String query = """
            INSERT INTO patients (
                patient_id, first_name, last_name, date_of_birth, 
                gender, medicare_number, phone, email,
                emergency_contact_name, emergency_contact_phone,
                medical_conditions, needs_isolation, 
                admission_date, current_bed_id, status
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        
        Connection conn = null;
        PreparedStatement stmt = null;
        
        try {
            conn = dbConnection.getConnection();
            
            // Generate unique medicare number
            String medicareNumber = generateUniqueMedicareNumber();
            
            // Check if medicare number already exists (extra safety)
            PreparedStatement checkStmt = conn.prepareStatement(
                "SELECT COUNT(*) FROM patients WHERE medicare_number = ?"
            );
            checkStmt.setString(1, medicareNumber);
            ResultSet rs = checkStmt.executeQuery();
            
            if (rs.next() && rs.getInt(1) > 0) {
                // If by chance it exists, generate a new one
                medicareNumber = generateUniqueMedicareNumber();
            }
            checkStmt.close();
            
            stmt = conn.prepareStatement(query);
            
            // Set all parameters
            stmt.setString(1, patient.getId());
            
            // Split name into first and last
            String[] nameParts = patient.getName().split(" ", 2);
            stmt.setString(2, nameParts[0]);
            stmt.setString(3, nameParts.length > 1 ? nameParts[1] : "");
            
            // Calculate date of birth from age (approximate)
            java.sql.Date dob = new java.sql.Date(
                System.currentTimeMillis() - ((long)patient.getAge() * 365L * 24 * 60 * 60 * 1000)
            );
            stmt.setDate(4, dob);
            
            // Convert gender format
            stmt.setString(5, patient.getGender().equals("M") ? "MALE" : "FEMALE");
            
            // Use generated unique medicare number
            stmt.setString(6, medicareNumber);
            
            // Generate a unique phone number if not provided
            String phone = patient.getPhone();
            if (phone == null || phone.isEmpty() || phone.equals("0000000000")) {
                phone = "555" + String.format("%07d", (int)(Math.random() * 10000000));
            }
            stmt.setString(7, phone);
            
            // Generate email based on patient ID
            stmt.setString(8, patient.getId().toLowerCase() + "@healthcare.com");
            
            // Emergency contact info
            stmt.setString(9, patient.getEmergencyContact() != null ? patient.getEmergencyContact() : "Emergency Contact");
            stmt.setString(10, patient.getEmergencyPhone() != null ? patient.getEmergencyPhone() : "555-0000");
            
            // Medical info
            stmt.setString(11, patient.getMedicalCondition());
            stmt.setBoolean(12, patient.needsIsolation());
            
            // Admission info
            stmt.setTimestamp(13, new Timestamp(System.currentTimeMillis()));
            stmt.setString(14, patient.getCurrentBedId());
            stmt.setString(15, "ADMITTED");
            
            int result = stmt.executeUpdate();
            
            // Verify the insert
            if (result > 0) {
                LOGGER.info("Patient " + patient.getId() + " inserted successfully with medicare number: " + medicareNumber);
                
                // Update patient object with generated medicare number
                patient.setMedicareNumber(medicareNumber);
                
                // Verify by querying back
                PreparedStatement verifyStmt = conn.prepareStatement(
                    "SELECT patient_id FROM patients WHERE patient_id = ?"
                );
                verifyStmt.setString(1, patient.getId());
                ResultSet verifyRs = verifyStmt.executeQuery();
                
                if (verifyRs.next()) {
                    LOGGER.info("Verified: Patient " + patient.getId() + " exists in database");
                    return true;
                } else {
                    LOGGER.warning("Warning: Could not verify patient in database after insert");
                    return false;
                }
            }
            
            return false;
            
        } catch (SQLException e) {
            LOGGER.severe("Failed to add patient: " + e.getMessage());
            LOGGER.severe("SQL Error: " + e.getMessage());
            e.printStackTrace();
            throw e;
        } finally {
            // Don't close the connection if using singleton pattern
            if (stmt != null) {
                try { stmt.close(); } catch (SQLException e) {}
            }
        }
    }
    
    public Patient getById(String patientId) throws SQLException {
        String query = "SELECT * FROM patients WHERE patient_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, patientId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToPatient(rs);
            }
        }
        return null;
    }
    
    public List<Patient> getAllActivePatients() throws SQLException {
        List<Patient> patients = new ArrayList<>();
        String query = "SELECT * FROM patients WHERE status = 'ADMITTED'";
        
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                patients.add(mapResultSetToPatient(rs));
            }
        }
        return patients;
    }
    
    public List<Patient> getPatientsByWard(String wardId) throws SQLException {
        List<Patient> patients = new ArrayList<>();
        String query = """
            SELECT p.* FROM patients p 
            JOIN beds b ON p.current_bed_id = b.bed_id 
            JOIN rooms r ON b.room_id = r.room_id
            WHERE r.ward_id = ? AND p.status = 'ADMITTED'
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, wardId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                patients.add(mapResultSetToPatient(rs));
            }
        }
        return patients;
    }
    
    public boolean updatePatient(Patient patient) throws SQLException {
        String query = """
            UPDATE patients SET first_name = ?, last_name = ?, 
                              medical_conditions = ?, needs_isolation = ?, 
                              current_bed_id = ?,
                              emergency_contact_name = ?, emergency_contact_phone = ?
            WHERE patient_id = ?
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            // Split name into first and last name
            String[] nameParts = patient.getName().split(" ", 2);
            stmt.setString(1, nameParts[0]);
            stmt.setString(2, nameParts.length > 1 ? nameParts[1] : "");
            stmt.setString(3, patient.getMedicalCondition());
            stmt.setBoolean(4, patient.needsIsolation());
            stmt.setString(5, patient.getCurrentBedId());
            stmt.setString(6, patient.getEmergencyContact());
            stmt.setString(7, patient.getEmergencyPhone());
            stmt.setString(8, patient.getId());
            
            int result = stmt.executeUpdate();
            
            if (result > 0) {
                LOGGER.info("Patient " + patient.getId() + " updated successfully");
            }
            
            return result > 0;
        }
    }
    
    public boolean dischargePatient(String patientId) throws SQLException {
        String query = """
            UPDATE patients SET status = 'DISCHARGED', 
                              discharge_date = CURRENT_TIMESTAMP, 
                              current_bed_id = NULL 
            WHERE patient_id = ?
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, patientId);
            int result = stmt.executeUpdate();
            
            if (result > 0) {
                LOGGER.info("Patient " + patientId + " discharged successfully");
            }
            
            return result > 0;
        }
    }
    
    private Patient mapResultSetToPatient(ResultSet rs) throws SQLException {
        // Combine first_name and last_name
        String fullName = rs.getString("first_name") + " " + rs.getString("last_name");
        
        // Calculate age from date_of_birth
        Date dob = rs.getDate("date_of_birth");
        int age = calculateAge(dob);
        
        // Get medical conditions
        String medicalConditions = rs.getString("medical_conditions");
        if (medicalConditions == null) medicalConditions = "";
        
        // Convert gender from database format (MALE/FEMALE) to model format (M/F)
        String dbGender = rs.getString("gender");
        String modelGender = convertGenderFromDatabase(dbGender);
        
        Patient patient = new Patient(
            rs.getString("patient_id"),
            fullName.trim(),
            age,
            modelGender,
            medicalConditions,
            rs.getBoolean("needs_isolation")
        );
        
        patient.setCurrentBedId(rs.getString("current_bed_id"));
        
        // Set medicare number
        patient.setMedicareNumber(rs.getString("medicare_number"));
        
        // Set phone
        patient.setPhone(rs.getString("phone"));
        
        String emergencyContactName = rs.getString("emergency_contact_name");
        String emergencyContactPhone = rs.getString("emergency_contact_phone");
        if (emergencyContactName != null && emergencyContactPhone != null) {
            patient.setEmergencyContact(emergencyContactName, emergencyContactPhone);
        }
        
        // Check if discharged based on status
        String status = rs.getString("status");
        if ("DISCHARGED".equals(status)) {
            patient.discharge();
        }
        
        // Set admission date
        Timestamp admissionDate = rs.getTimestamp("admission_date");
        if (admissionDate != null) {
            patient.setAdmissionDate(new java.util.Date(admissionDate.getTime()));
        }
        
        return patient;
    }
    
    private int calculateAge(Date birthDate) {
        if (birthDate == null) return 0;
        
        long ageInMillis = System.currentTimeMillis() - birthDate.getTime();
        return (int) (ageInMillis / (365.25 * 24 * 60 * 60 * 1000));
    }
    
    /**
     * Convert gender from model format (M/F) to database format (MALE/FEMALE)
     */
    private String convertGenderToDatabase(String gender) {
        if ("M".equals(gender)) {
            return "MALE";
        } else if ("F".equals(gender)) {
            return "FEMALE";
        }
        return gender; // Return as-is if already in correct format
    }
    
    /**
     * Convert gender from database format (MALE/FEMALE) to model format (M/F)
     */
    private String convertGenderFromDatabase(String dbGender) {
        if ("MALE".equals(dbGender)) {
            return "M";
        } else if ("FEMALE".equals(dbGender)) {
            return "F";
        }
        // If it's already M or F, return as-is
        return dbGender;
    }
}