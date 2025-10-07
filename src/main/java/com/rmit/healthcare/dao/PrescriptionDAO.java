// ============= PrescriptionDAO.java =============
package com.rmit.healthcare.dao;

import com.rmit.healthcare.model.*;
import java.sql.*;
import java.util.*;
import java.util.Date;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Data Access Object for Prescription and Medication operations.
 * Design Decision: Handles all prescription and medication-related database operations.
 * Implements transaction management for data consistency.
 */
public class PrescriptionDAO {
    private static final Logger LOGGER = Logger.getLogger(PrescriptionDAO.class.getName());
    private DatabaseConnection dbConnection;
    
    public PrescriptionDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    /**
     * Add a new prescription with medicines
     */
    public boolean addPrescription(Prescription prescription) throws SQLException {
        Connection conn = null;
        PreparedStatement prescStmt = null;
        PreparedStatement medStmt = null;
        
        try {
            conn = dbConnection.getConnection();
            conn.setAutoCommit(false);
            
            // Insert prescription
            String prescQuery = """
                INSERT INTO prescriptions (prescription_id, patient_id, doctor_id, 
                                         prescription_date, valid_until, diagnosis, notes, is_active)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
            
            prescStmt = conn.prepareStatement(prescQuery);
            prescStmt.setString(1, prescription.getPrescriptionId());
            prescStmt.setString(2, prescription.getPatientId());
            prescStmt.setString(3, prescription.getDoctorId());
            prescStmt.setTimestamp(4, new Timestamp(prescription.getPrescriptionDate().getTime()));
            prescStmt.setDate(5, new java.sql.Date(prescription.getValidUntil().getTime()));
            prescStmt.setString(6, prescription.getDiagnosis());
            prescStmt.setString(7, prescription.getNotes());
            prescStmt.setBoolean(8, prescription.isActive());
            
            int prescResult = prescStmt.executeUpdate();
            
            if (prescResult == 0) {
                conn.rollback();
                return false;
            }
            
            // Insert medicines
            if (!prescription.getMedicines().isEmpty()) {
                String medQuery = """
                    INSERT INTO medicines (medicine_id, prescription_id, name, dosage, 
                                          frequency, administration_time, route, instructions)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
                
                medStmt = conn.prepareStatement(medQuery);
                
                for (Medicine medicine : prescription.getMedicines()) {
                    medStmt.setString(1, medicine.getMedicineId());
                    medStmt.setString(2, prescription.getPrescriptionId());
                    medStmt.setString(3, medicine.getName());
                    medStmt.setString(4, medicine.getDosage());
                    medStmt.setString(5, medicine.getFrequency());
                    medStmt.setString(6, medicine.getAdministrationTime());
                    medStmt.setString(7, medicine.getRoute());
                    medStmt.setString(8, medicine.getInstructions());
                    medStmt.addBatch();
                }
                
                medStmt.executeBatch();
            }
            
            conn.commit();
            LOGGER.info("Prescription added successfully: " + prescription.getPrescriptionId());
            return true;
            
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    LOGGER.log(Level.SEVERE, "Error rolling back transaction", ex);
                }
            }
            LOGGER.log(Level.SEVERE, "Error adding prescription", e);
            throw e;
        } finally {
            closeResources(prescStmt, null);
            closeResources(medStmt, null);
            if (conn != null) {
                conn.setAutoCommit(true);
            }
        }
    }
    
    /**
     * Get prescription by ID
     */
    public Prescription getPrescriptionById(String prescriptionId) throws SQLException {
        String query = "SELECT * FROM prescriptions WHERE prescription_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, prescriptionId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                Prescription prescription = mapResultSetToPrescription(rs);
                loadMedicinesForPrescription(prescription);
                return prescription;
            }
            
            return null;
        }
    }
    
    /**
     * Get all prescriptions for a patient
     */
    public List<Prescription> getPatientPrescriptions(String patientId) throws SQLException {
        List<Prescription> prescriptions = new ArrayList<>();
        String query = """
            SELECT * FROM prescriptions 
            WHERE patient_id = ? 
            ORDER BY prescription_date DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, patientId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Prescription prescription = mapResultSetToPrescription(rs);
                loadMedicinesForPrescription(prescription);
                prescriptions.add(prescription);
            }
            
            LOGGER.info("Retrieved " + prescriptions.size() + " prescriptions for patient: " + patientId);
            return prescriptions;
        }
    }
    
    /**
     * Get active prescriptions for a patient
     */
    public List<Prescription> getActivePatientPrescriptions(String patientId) throws SQLException {
        List<Prescription> prescriptions = new ArrayList<>();
        String query = """
            SELECT * FROM prescriptions 
            WHERE patient_id = ? 
            AND is_active = TRUE 
            AND valid_until >= CURDATE()
            ORDER BY prescription_date DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, patientId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Prescription prescription = mapResultSetToPrescription(rs);
                loadMedicinesForPrescription(prescription);
                prescriptions.add(prescription);
            }
            
            return prescriptions;
        }
    }
    
    /**
     * Get prescriptions by doctor
     */
    public List<Prescription> getDoctorPrescriptions(String doctorId) throws SQLException {
        List<Prescription> prescriptions = new ArrayList<>();
        String query = """
            SELECT * FROM prescriptions 
            WHERE doctor_id = ? 
            ORDER BY prescription_date DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, doctorId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Prescription prescription = mapResultSetToPrescription(rs);
                loadMedicinesForPrescription(prescription);
                prescriptions.add(prescription);
            }
            
            return prescriptions;
        }
    }
    
    /**
     * Update prescription
     */
    public boolean updatePrescription(Prescription prescription) throws SQLException {
        String query = """
            UPDATE prescriptions 
            SET valid_until = ?, diagnosis = ?, notes = ?, is_active = ?
            WHERE prescription_id = ?
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setDate(1, new java.sql.Date(prescription.getValidUntil().getTime()));
            stmt.setString(2, prescription.getDiagnosis());
            stmt.setString(3, prescription.getNotes());
            stmt.setBoolean(4, prescription.isActive());
            stmt.setString(5, prescription.getPrescriptionId());
            
            int result = stmt.executeUpdate();
            conn.commit();
            
            if (result > 0) {
                LOGGER.info("Prescription updated: " + prescription.getPrescriptionId());
                return true;
            }
            
            return false;
        }
    }
    
    /**
     * Deactivate prescription
     */
    public boolean deactivatePrescription(String prescriptionId) throws SQLException {
        String query = "UPDATE prescriptions SET is_active = FALSE WHERE prescription_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, prescriptionId);
            int result = stmt.executeUpdate();
            conn.commit();
            
            if (result > 0) {
                LOGGER.info("Prescription deactivated: " + prescriptionId);
                return true;
            }
            
            return false;
        }
    }
    
    /**
     * Add medication record
     */
    public boolean addMedicationRecord(MedicationRecord record) throws SQLException {
        String query = """
            INSERT INTO medication_records (record_id, patient_id, nurse_id, prescription_id,
                                          medicine_id, scheduled_time, administered_time,
                                          was_administered, notes, reason_not_given)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, record.getRecordId());
            stmt.setString(2, record.getPatientId());
            stmt.setString(3, record.getNurseId());
            stmt.setString(4, record.getPrescriptionId());
            stmt.setString(5, record.getMedicine().getMedicineId());
            stmt.setTimestamp(6, new Timestamp(record.getScheduledTime().getTime()));
            
            if (record.getAdministeredTime() != null) {
                stmt.setTimestamp(7, new Timestamp(record.getAdministeredTime().getTime()));
            } else {
                stmt.setNull(7, Types.TIMESTAMP);
            }
            
            stmt.setBoolean(8, record.wasAdministered());
            stmt.setString(9, record.getNotes());
            stmt.setString(10, record.getReasonNotGiven());
            
            int result = stmt.executeUpdate();
            conn.commit();
            
            if (result > 0) {
                LOGGER.info("Medication record added: " + record.getRecordId());
                return true;
            }
            
            return false;
        }
    }
    
    /**
     * Get medication records for a patient
     */
    public List<MedicationRecord> getPatientMedicationRecords(String patientId) throws SQLException {
        List<MedicationRecord> records = new ArrayList<>();
        String query = """
            SELECT mr.*, m.name, m.dosage, m.frequency, m.administration_time, m.route, m.instructions
            FROM medication_records mr
            JOIN medicines m ON mr.medicine_id = m.medicine_id
            WHERE mr.patient_id = ?
            ORDER BY mr.scheduled_time DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, patientId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                MedicationRecord record = mapResultSetToMedicationRecord(rs);
                records.add(record);
            }
            
            LOGGER.info("Retrieved " + records.size() + " medication records for patient: " + patientId);
            return records;
        }
    }
    
    /**
     * Get pending medications for a nurse
     */
    public List<MedicationRecord> getPendingMedications(String nurseId) throws SQLException {
        List<MedicationRecord> records = new ArrayList<>();
        String query = """
            SELECT mr.*, m.name, m.dosage, m.frequency, m.administration_time, m.route, 
                   m.instructions, p.name as patient_name, p.current_bed_id
            FROM medication_records mr
            JOIN medicines m ON mr.medicine_id = m.medicine_id
            JOIN patients p ON mr.patient_id = p.id
            WHERE mr.was_administered = FALSE
            AND mr.scheduled_time <= NOW()
            AND mr.scheduled_time >= DATE_SUB(NOW(), INTERVAL 24 HOUR)
            AND p.is_discharged = FALSE
            ORDER BY mr.scheduled_time ASC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                MedicationRecord record = mapResultSetToMedicationRecord(rs);
                records.add(record);
            }
            
            return records;
        }
    }
    
    /**
     * Update medication record as administered
     */
    public boolean markMedicationAsAdministered(String recordId, String nurseId, String notes) 
            throws SQLException {
        String query = """
            UPDATE medication_records 
            SET administered_time = NOW(), was_administered = TRUE, 
                nurse_id = ?, notes = ?
            WHERE record_id = ?
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, nurseId);
            stmt.setString(2, notes);
            stmt.setString(3, recordId);
            
            int result = stmt.executeUpdate();
            conn.commit();
            
            if (result > 0) {
                LOGGER.info("Medication marked as administered: " + recordId);
                return true;
            }
            
            return false;
        }
    }
    
    /**
     * Mark medication as not given
     */
    public boolean markMedicationAsNotGiven(String recordId, String nurseId, String reason) 
            throws SQLException {
        String query = """
            UPDATE medication_records 
            SET was_administered = FALSE, nurse_id = ?, reason_not_given = ?
            WHERE record_id = ?
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, nurseId);
            stmt.setString(2, reason);
            stmt.setString(3, recordId);
            
            int result = stmt.executeUpdate();
            conn.commit();
            
            if (result > 0) {
                LOGGER.info("Medication marked as not given: " + recordId + ", Reason: " + reason);
                return true;
            }
            
            return false;
        }
    }
    
    /**
     * Get medicines for a prescription
     */
    private void loadMedicinesForPrescription(Prescription prescription) throws SQLException {
        String query = "SELECT * FROM medicines WHERE prescription_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, prescription.getPrescriptionId());
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Medicine medicine = mapResultSetToMedicine(rs);
                prescription.addMedicine(medicine);
            }
        }
    }
    
    /**
     * Get medicine by ID
     */
    public Medicine getMedicineById(String medicineId) throws SQLException {
        String query = "SELECT * FROM medicines WHERE medicine_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, medicineId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToMedicine(rs);
            }
            
            return null;
        }
    }
    
    /**
     * Get medication administration statistics
     */
    public Map<String, Object> getMedicationStatistics(String patientId, Date startDate, Date endDate) 
            throws SQLException {
        Map<String, Object> stats = new HashMap<>();
        
        String query = """
            SELECT 
                COUNT(*) as total_scheduled,
                SUM(CASE WHEN was_administered = TRUE THEN 1 ELSE 0 END) as administered,
                SUM(CASE WHEN was_administered = FALSE THEN 1 ELSE 0 END) as missed
            FROM medication_records
            WHERE patient_id = ?
            AND scheduled_time BETWEEN ? AND ?
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, patientId);
            stmt.setTimestamp(2, new Timestamp(startDate.getTime()));
            stmt.setTimestamp(3, new Timestamp(endDate.getTime()));
            
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                stats.put("total_scheduled", rs.getInt("total_scheduled"));
                stats.put("administered", rs.getInt("administered"));
                stats.put("missed", rs.getInt("missed"));
                
                int administered = rs.getInt("administered");
                int total = rs.getInt("total_scheduled");
                if (total > 0) {
                    double compliance = (double) administered / total * 100;
                    stats.put("compliance_rate", compliance);
                }
            }
            
            return stats;
        }
    }
    
    /**
     * Generate medication schedule for the next 24 hours
     */
    public void generateMedicationSchedule() throws SQLException {
        String query = """
            SELECT p.prescription_id, p.patient_id, m.medicine_id, m.administration_time
            FROM prescriptions p
            JOIN medicines m ON p.prescription_id = m.prescription_id
            JOIN patients pt ON p.patient_id = pt.id
            WHERE p.is_active = TRUE
            AND p.valid_until >= CURDATE()
            AND pt.is_discharged = FALSE
        """;
        
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            ResultSet rs = stmt.executeQuery(query);
            
            while (rs.next()) {
                // Parse administration times and create records
                String times = rs.getString("administration_time");
                if (times != null && !times.isEmpty()) {
                    String[] timeArray = times.split(",");
                    for (String time : timeArray) {
                        createScheduledMedicationRecord(
                            rs.getString("patient_id"),
                            rs.getString("prescription_id"),
                            rs.getString("medicine_id"),
                            time.trim()
                        );
                    }
                }
            }
            
            conn.commit();
            LOGGER.info("Medication schedule generated successfully");
        }
    }
    
    /**
     * Create scheduled medication record
     */
    private void createScheduledMedicationRecord(String patientId, String prescriptionId, 
                                                 String medicineId, String time) throws SQLException {
        // Check if record already exists for today
        String checkQuery = """
            SELECT COUNT(*) FROM medication_records 
            WHERE patient_id = ? AND prescription_id = ? AND medicine_id = ?
            AND DATE(scheduled_time) = CURDATE()
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkQuery)) {
            
            checkStmt.setString(1, patientId);
            checkStmt.setString(2, prescriptionId);
            checkStmt.setString(3, medicineId);
            
            ResultSet rs = checkStmt.executeQuery();
            rs.next();
            
            if (rs.getInt(1) == 0) {
                // Create new record
                String insertQuery = """
                    INSERT INTO medication_records (record_id, patient_id, nurse_id, prescription_id,
                                                  medicine_id, scheduled_time, was_administered)
                    VALUES (?, ?, NULL, ?, ?, ?, FALSE)
                """;
                
                try (PreparedStatement insertStmt = conn.prepareStatement(insertQuery)) {
                    String recordId = "MR-" + UUID.randomUUID().toString();
                    insertStmt.setString(1, recordId);
                    insertStmt.setString(2, patientId);
                    insertStmt.setString(3, prescriptionId);
                    insertStmt.setString(4, medicineId);
                    
                    // Create timestamp for today at specified time
                    String scheduledTime = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new Date()) 
                                          + " " + time + ":00";
                    insertStmt.setTimestamp(5, Timestamp.valueOf(scheduledTime));
                    
                    insertStmt.executeUpdate();
                }
            }
        }
    }
    
    /**
     * Map ResultSet to Prescription
     */
    private Prescription mapResultSetToPrescription(ResultSet rs) throws SQLException {
        Prescription prescription = new Prescription(
            rs.getString("prescription_id"),
            rs.getString("patient_id"),
            rs.getString("doctor_id"),
            rs.getString("diagnosis")
        );
        
        prescription.setNotes(rs.getString("notes"));
        prescription.setValidUntil(rs.getDate("valid_until"));
        
        if (!rs.getBoolean("is_active")) {
            prescription.deactivate();
        }
        
        return prescription;
    }
    
    /**
     * Map ResultSet to Medicine
     */
    private Medicine mapResultSetToMedicine(ResultSet rs) throws SQLException {
        Medicine medicine = new Medicine(
            rs.getString("medicine_id"),
            rs.getString("name"),
            rs.getString("dosage"),
            rs.getString("frequency"),
            rs.getString("administration_time"),
            rs.getString("route")
        );
        
        medicine.setInstructions(rs.getString("instructions"));
        return medicine;
    }
    
    /**
     * Map ResultSet to MedicationRecord
     */
    private MedicationRecord mapResultSetToMedicationRecord(ResultSet rs) throws SQLException {
        // Create Medicine object
        Medicine medicine = new Medicine(
            rs.getString("medicine_id"),
            rs.getString("name"),
            rs.getString("dosage"),
            rs.getString("frequency"),
            rs.getString("administration_time"),
            rs.getString("route")
        );
        medicine.setInstructions(rs.getString("instructions"));
        
        // Create MedicationRecord
        MedicationRecord record = new MedicationRecord(
            rs.getString("record_id"),
            rs.getString("patient_id"),
            rs.getString("nurse_id"),
            rs.getString("prescription_id"),
            medicine,
            rs.getTimestamp("scheduled_time")
        );
        
        if (rs.getBoolean("was_administered")) {
            record.markAsAdministered(rs.getString("notes"));
            if (rs.getTimestamp("administered_time") != null) {
                // Set administered time through reflection or add setter
            }
        } else if (rs.getString("reason_not_given") != null) {
            record.markAsNotGiven(rs.getString("reason_not_given"));
        }
        
        return record;
    }
    
    /**
     * Close database resources
     */
    private void closeResources(Statement stmt, ResultSet rs) {
        try {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error closing resources", e);
        }
    }
}