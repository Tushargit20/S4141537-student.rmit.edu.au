// ============= DataPersistenceService.java =============
package com.rmit.healthcare.service;

import com.rmit.healthcare.model.*;
import com.rmit.healthcare.dao.*;
import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.Date;
import java.util.zip.*;
import java.util.logging.Logger;
import java.util.logging.Level;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/**
 * Service for data persistence, backup, and archival.
 * Design Decision: Centralized data management with multiple persistence strategies.
 * Supports serialization, JSON export, CSV export, and database backup.
 */
public class DataPersistenceService {
    private static final Logger LOGGER = Logger.getLogger(DataPersistenceService.class.getName());
    private static DataPersistenceService instance;
    
    // Data directories
    private static final String BACKUP_DIR = "data/backups/";
    private static final String ARCHIVE_DIR = "data/archives/";
    private static final String EXPORT_DIR = "data/exports/";
    private static final String TEMP_DIR = "data/temp/";
    
    // File formats
    private static final String SERIALIZATION_EXT = ".ser";
    private static final String JSON_EXT = ".json";
    private static final String CSV_EXT = ".csv";
    private static final String ZIP_EXT = ".zip";
    
    // Configuration
    private static final int MAX_BACKUP_FILES = 30;
    private static final long BACKUP_RETENTION_DAYS = 30;
    
    private ObjectMapper jsonMapper;
    private SimpleDateFormat dateFormat;
    
    private DataPersistenceService() {
        initializeDirectories();
        this.jsonMapper = new ObjectMapper();
        this.jsonMapper.enable(SerializationFeature.INDENT_OUTPUT);
        this.dateFormat = new SimpleDateFormat("yyyyMMdd_HHmmss");
        
        // Start automatic backup thread
        startAutoBackupThread();
        
        // Clean old backups on startup
        cleanOldBackups();
    }
    
    public static synchronized DataPersistenceService getInstance() {
        if (instance == null) {
            instance = new DataPersistenceService();
        }
        return instance;
    }
    
    /**
     * Initialize data directories
     */
    private void initializeDirectories() {
        String[] directories = {BACKUP_DIR, ARCHIVE_DIR, EXPORT_DIR, TEMP_DIR};
        
        for (String dir : directories) {
            try {
                Files.createDirectories(Paths.get(dir));
                LOGGER.info("Directory created/verified: " + dir);
            } catch (IOException e) {
                LOGGER.log(Level.WARNING, "Failed to create directory: " + dir, e);
            }
        }
    }
    
    /**
     * Save complete system state
     */
    public void saveSystemState(List<Ward> wards, List<Patient> patients, List<Staff> staff) 
            throws IOException {
        String timestamp = dateFormat.format(new Date());
        String baseFilename = "backup_" + timestamp;
        
        // Create system state object
        SystemState state = new SystemState();
        state.setTimestamp(new Date());
        state.setWards(wards);
        state.setPatients(patients);
        state.setStaff(staff);
        
        // Save in multiple formats for redundancy
        saveAsSerializedObject(state, baseFilename);
        saveAsJSON(state, baseFilename);
        
        // Create compressed backup
        createCompressedBackup(baseFilename);
        
        LOGGER.info("System state saved: " + baseFilename);
    }
    
    /**
     * Save as serialized object
     */
    private void saveAsSerializedObject(SystemState state, String baseFilename) throws IOException {
        String filename = BACKUP_DIR + baseFilename + SERIALIZATION_EXT;
        
        try (ObjectOutputStream oos = new ObjectOutputStream(
                new BufferedOutputStream(new FileOutputStream(filename)))) {
            
            oos.writeObject(state);
            LOGGER.fine("Serialized backup created: " + filename);
        }
    }
    
    /**
     * Save as JSON
     */
    private void saveAsJSON(SystemState state, String baseFilename) throws IOException {
        String filename = BACKUP_DIR + baseFilename + JSON_EXT;
        
        try {
            jsonMapper.writeValue(new File(filename), state);
            LOGGER.fine("JSON backup created: " + filename);
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to create JSON backup", e);
        }
    }
    
    /**
     * Create compressed backup
     */
    private void createCompressedBackup(String baseFilename) {
        String zipFilename = BACKUP_DIR + baseFilename + ZIP_EXT;
        
        try (ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(zipFilename))) {
            
            // Add serialized file
            String serFile = baseFilename + SERIALIZATION_EXT;
            addToZip(BACKUP_DIR + serFile, serFile, zos);
            
            // Add JSON file
            String jsonFile = baseFilename + JSON_EXT;
            addToZip(BACKUP_DIR + jsonFile, jsonFile, zos);
            
            LOGGER.fine("Compressed backup created: " + zipFilename);
            
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to create compressed backup", e);
        }
    }
    
    /**
     * Add file to zip
     */
    private void addToZip(String filePath, String zipEntryName, ZipOutputStream zos) 
            throws IOException {
        File file = new File(filePath);
        if (!file.exists()) return;
        
        try (FileInputStream fis = new FileInputStream(file)) {
            ZipEntry zipEntry = new ZipEntry(zipEntryName);
            zos.putNextEntry(zipEntry);
            
            byte[] buffer = new byte[1024];
            int length;
            while ((length = fis.read(buffer)) > 0) {
                zos.write(buffer, 0, length);
            }
            
            zos.closeEntry();
        }
    }
    
    /**
     * Load system state from backup
     */
    public SystemState loadSystemState(String filename) throws IOException, ClassNotFoundException {
        String fullPath = BACKUP_DIR + filename;
        
        if (filename.endsWith(SERIALIZATION_EXT)) {
            return loadFromSerialization(fullPath);
        } else if (filename.endsWith(JSON_EXT)) {
            return loadFromJSON(fullPath);
        } else if (filename.endsWith(ZIP_EXT)) {
            return loadFromZip(fullPath);
        } else {
            throw new IOException("Unsupported file format: " + filename);
        }
    }
    
    /**
     * Load from serialization
     */
    private SystemState loadFromSerialization(String filename) 
            throws IOException, ClassNotFoundException {
        try (ObjectInputStream ois = new ObjectInputStream(
                new BufferedInputStream(new FileInputStream(filename)))) {
            
            SystemState state = (SystemState) ois.readObject();
            LOGGER.info("System state loaded from: " + filename);
            return state;
        }
    }
    
    /**
     * Load from JSON
     */
    private SystemState loadFromJSON(String filename) throws IOException {
        SystemState state = jsonMapper.readValue(new File(filename), SystemState.class);
        LOGGER.info("System state loaded from JSON: " + filename);
        return state;
    }
    
    /**
     * Load from ZIP
     */
    private SystemState loadFromZip(String filename) throws IOException, ClassNotFoundException {
        // Extract and load serialized file from zip
        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(filename))) {
            ZipEntry entry;
            
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.getName().endsWith(SERIALIZATION_EXT)) {
                    // Extract to temp file
                    String tempFile = TEMP_DIR + entry.getName();
                    extractFile(zis, tempFile);
                    
                    // Load from temp file
                    SystemState state = loadFromSerialization(tempFile);
                    
                    // Clean up temp file
                    Files.deleteIfExists(Paths.get(tempFile));
                    
                    return state;
                }
            }
        }
        
        throw new IOException("No serialized file found in ZIP");
    }
    
    /**
     * Extract file from zip
     */
    private void extractFile(ZipInputStream zis, String destPath) throws IOException {
        try (BufferedOutputStream bos = new BufferedOutputStream(new FileOutputStream(destPath))) {
            byte[] buffer = new byte[1024];
            int length;
            while ((length = zis.read(buffer)) > 0) {
                bos.write(buffer, 0, length);
            }
        }
    }
    
    /**
     * Archive patient data when discharged
     */
    public void archivePatientData(String patientId, String data) {
        String date = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String filename = ARCHIVE_DIR + "patient_" + patientId + "_" + date + ".txt";
        
        try (PrintWriter writer = new PrintWriter(new BufferedWriter(new FileWriter(filename)))) {
            writer.println("=== PATIENT ARCHIVE ===");
            writer.println("Archive Date: " + new Date());
            writer.println("Patient ID: " + patientId);
            writer.println("=" .repeat(50));
            writer.println();
            writer.println(data);
            
            LOGGER.info("Patient data archived: " + filename);
            
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to archive patient data", e);
        }
    }
    
    /**
     * Export data to CSV
     */
    public void exportToCSV(String entityType, List<?> data, String filename) throws IOException {
        String fullPath = EXPORT_DIR + filename + CSV_EXT;
        
        try (PrintWriter writer = new PrintWriter(new FileWriter(fullPath))) {
            
            if (data.isEmpty()) {
                writer.println("No data to export");
                return;
            }
            
            // Write headers based on entity type
            switch (entityType.toUpperCase()) {
                case "PATIENT":
                    exportPatientsToCSV(writer, (List<Patient>) data);
                    break;
                case "STAFF":
                    exportStaffToCSV(writer, (List<Staff>) data);
                    break;
                case "PRESCRIPTION":
                    exportPrescriptionsToCSV(writer, (List<Prescription>) data);
                    break;
                default:
                    throw new IOException("Unsupported entity type: " + entityType);
            }
            
            LOGGER.info("Data exported to CSV: " + fullPath);
        }
    }
    
    /**
     * Export patients to CSV
     */
    private void exportPatientsToCSV(PrintWriter writer, List<Patient> patients) {
        // Write headers
        writer.println("ID,Name,Age,Gender,Admission Date,Medical Condition,Current Bed,Discharged");
        
        // Write data
        for (Patient patient : patients) {
            writer.printf("%s,%s,%d,%s,%s,\"%s\",%s,%s%n",
                patient.getId(),
                patient.getName(),
                patient.getAge(),
                patient.getGender(),
                patient.getAdmissionDate(),
                patient.getMedicalCondition(),
                patient.getCurrentBedId() != null ? patient.getCurrentBedId() : "",
                patient.isDischarged() ? "Yes" : "No"
            );
        }
    }
    
    /**
     * Export staff to CSV
     */
    private void exportStaffToCSV(PrintWriter writer, List<Staff> staffList) {
        // Write headers
        writer.println("ID,Name,Age,Gender,Username,Role,Active");
        
        // Write data
        for (Staff staff : staffList) {
            writer.printf("%s,%s,%d,%s,%s,%s,%s%n",
                staff.getId(),
                staff.getName(),
                staff.getAge(),
                staff.getGender(),
                staff.getUsername(),
                staff.getRole(),
                staff.isActive() ? "Yes" : "No"
            );
        }
    }
    
    /**
     * Export prescriptions to CSV
     */
    private void exportPrescriptionsToCSV(PrintWriter writer, List<Prescription> prescriptions) {
        // Write headers
        writer.println("Prescription ID,Patient ID,Doctor ID,Date,Diagnosis,Active");
        
        // Write data
        for (Prescription prescription : prescriptions) {
            writer.printf("%s,%s,%s,%s,\"%s\",%s%n",
                prescription.getPrescriptionId(),
                prescription.getPatientId(),
                prescription.getDoctorId(),
                prescription.getPrescriptionDate(),
                prescription.getDiagnosis(),
                prescription.isActive() ? "Yes" : "No"
            );
        }
    }
    
    /**
     * Backup database to SQL dump
     */
    public void backupDatabase() throws SQLException, IOException {
        String timestamp = dateFormat.format(new Date());
        String filename = BACKUP_DIR + "database_" + timestamp + ".sql";
        
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            
            // Write database structure and data
            writer.println("-- Healthcare Database Backup");
            writer.println("-- Generated: " + new Date());
            writer.println();
            
            // Export each table
            exportTableToSQL(conn, writer, "staff");
            exportTableToSQL(conn, writer, "patients");
            exportTableToSQL(conn, writer, "beds");
            exportTableToSQL(conn, writer, "prescriptions");
            exportTableToSQL(conn, writer, "medicines");
            exportTableToSQL(conn, writer, "medication_records");
            exportTableToSQL(conn, writer, "shifts");
            exportTableToSQL(conn, writer, "action_logs");
            
            LOGGER.info("Database backed up to: " + filename);
        }
    }
    
    /**
     * Export table to SQL
     */
    private void exportTableToSQL(Connection conn, PrintWriter writer, String tableName) 
            throws SQLException {
        writer.println("-- Table: " + tableName);
        writer.println("DELETE FROM " + tableName + ";");
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM " + tableName)) {
            
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();
            
            while (rs.next()) {
                StringBuilder insert = new StringBuilder("INSERT INTO ");
                insert.append(tableName).append(" VALUES (");
                
                for (int i = 1; i <= columnCount; i++) {
                    Object value = rs.getObject(i);
                    
                    if (value == null) {
                        insert.append("NULL");
                    } else if (value instanceof String || value instanceof Date) {
                        insert.append("'").append(value.toString().replace("'", "''")).append("'");
                    } else {
                        insert.append(value);
                    }
                    
                    if (i < columnCount) {
                        insert.append(", ");
                    }
                }
                
                insert.append(");");
                writer.println(insert.toString());
            }
            
            writer.println();
        }
    }
    
    /**
     * Get list of available backups
     */
    public List<BackupInfo> getAvailableBackups() {
        List<BackupInfo> backups = new ArrayList<>();
        
        try {
            Files.list(Paths.get(BACKUP_DIR))
                .filter(path -> !Files.isDirectory(path))
                .forEach(path -> {
                    try {
                        BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
                        BackupInfo info = new BackupInfo(
                            path.getFileName().toString(),
                            attrs.size(),
                            new Date(attrs.creationTime().toMillis())
                        );
                        backups.add(info);
                    } catch (IOException e) {
                        LOGGER.log(Level.WARNING, "Error reading backup file: " + path, e);
                    }
                });
                
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error listing backup files", e);
        }
        
        // Sort by date (newest first)
        backups.sort((a, b) -> b.getCreatedDate().compareTo(a.getCreatedDate()));
        
        return backups;
    }
    
    /**
     * Clean old backup files
     */
    private void cleanOldBackups() {
        try {
            long cutoffTime = System.currentTimeMillis() - (BACKUP_RETENTION_DAYS * 24 * 60 * 60 * 1000);
            
            Files.list(Paths.get(BACKUP_DIR))
                .filter(path -> !Files.isDirectory(path))
                .forEach(path -> {
                    try {
                        BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
                        if (attrs.creationTime().toMillis() < cutoffTime) {
                            Files.delete(path);
                            LOGGER.info("Deleted old backup: " + path.getFileName());
                        }
                    } catch (IOException e) {
                        LOGGER.log(Level.WARNING, "Error processing backup file: " + path, e);
                    }
                });
                
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error cleaning old backups", e);
        }
    }
    
    /**
     * Start automatic backup thread
     */
    private void startAutoBackupThread() {
        Thread backupThread = new Thread(() -> {
            while (true) {
                try {
                    // Wait 24 hours
                    Thread.sleep(24 * 60 * 60 * 1000);
                    
                    // Perform automatic backup
                    performAutomaticBackup();
                    
                } catch (InterruptedException e) {
                    break;
                } catch (Exception e) {
                    LOGGER.log(Level.SEVERE, "Error in automatic backup", e);
                }
            }
        });
        
        backupThread.setDaemon(true);
        backupThread.setName("AutoBackupThread");
        backupThread.start();
        
        LOGGER.info("Automatic backup thread started");
    }
    
    /**
     * Perform automatic backup
     */
    private void performAutomaticBackup() {
        try {
            // Get current system state
            CareHome careHome = CareHome.getInstance();
            List<Ward> wards = careHome.getWards();
            List<Patient> patients = careHome.getAllActivePatients();
            List<Staff> staff = careHome.getAllStaff();
            
            // Save system state
            saveSystemState(wards, patients, staff);
            
            // Backup database
            backupDatabase();
            
            // Clean old backups
            cleanOldBackups();
            
            LOGGER.info("Automatic backup completed successfully");
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Automatic backup failed", e);
        }
    }
    
    /**
     * System state wrapper class
     */
    public static class SystemState implements Serializable {
        private static final long serialVersionUID = 1L;
        
        private Date timestamp;
        private List<Ward> wards;
        private List<Patient> patients;
        private List<Staff> staff;
        
        // Getters and Setters
        public Date getTimestamp() { return timestamp; }
        public void setTimestamp(Date timestamp) { this.timestamp = timestamp; }
        
        public List<Ward> getWards() { return wards; }
        public void setWards(List<Ward> wards) { this.wards = wards; }
        
        public List<Patient> getPatients() { return patients; }
        public void setPatients(List<Patient> patients) { this.patients = patients; }
        
        public List<Staff> getStaff() { return staff; }
        public void setStaff(List<Staff> staff) { this.staff = staff; }
    }
    
    /**
     * Backup information class
     */
    public static class BackupInfo {
        private String filename;
        private long size;
        private Date createdDate;
        
        public BackupInfo(String filename, long size, Date createdDate) {
            this.filename = filename;
            this.size = size;
            this.createdDate = createdDate;
        }
        
        // Getters
        public String getFilename() { return filename; }
        public long getSize() { return size; }
        public Date getCreatedDate() { return createdDate; }
        
        public String getFormattedSize() {
            if (size < 1024) return size + " B";
            if (size < 1024 * 1024) return (size / 1024) + " KB";
            return (size / (1024 * 1024)) + " MB";
        }
    }
}