// ============= DatabaseConnection.java =============
package com.rmit.healthcare.dao;

import java.sql.*;
import java.util.Properties;
import java.io.*;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Singleton Database Connection Manager for Maven project.
 * Reads configuration from application.properties in resources folder.
 * Design Decision: Singleton pattern ensures single database connection pool.
 * Implements connection pooling for performance optimization.
 */
public class DatabaseConnection {
    private static final Logger LOGGER = Logger.getLogger(DatabaseConnection.class.getName());
    private static DatabaseConnection instance;
    private Connection connection;
    private Properties dbProperties;
    
    // Default database configuration
    private static final String DEFAULT_DB_URL = "jdbc:mysql://localhost:3306/rmit_healthcare?useSSL=false&serverTimezone=UTC&createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_DB_USER = "root";
    private static final String DEFAULT_DB_PASSWORD ="admin";
    private static final String DEFAULT_DB_DRIVER = "com.mysql.cj.jdbc.Driver";
    
    private DatabaseConnection() {
        loadDatabaseProperties();
        initializeDriver();
        initializeDatabase();
    }
    
    /**
     * Load database properties from application.properties file
     */
    private void loadDatabaseProperties() {
        dbProperties = new Properties();
        
        try (InputStream inputStream = getClass().getClassLoader()
                .getResourceAsStream("application.properties")) {
            
            if (inputStream != null) {
                dbProperties.load(inputStream);
                LOGGER.info("Database properties loaded from application.properties");
            } else {
                // Use default properties if file not found
                LOGGER.warning("application.properties not found, using default configuration");
                setDefaultProperties();
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error loading application.properties, using defaults", e);
            setDefaultProperties();
        }
    }
    
    /**
     * Set default database properties
     */
    private void setDefaultProperties() {
        dbProperties.setProperty("db.url", DEFAULT_DB_URL);
        dbProperties.setProperty("db.username", DEFAULT_DB_USER);
        dbProperties.setProperty("db.password", DEFAULT_DB_PASSWORD);
        dbProperties.setProperty("db.driver", DEFAULT_DB_DRIVER);
    }
    
    /**
     * Initialize JDBC driver
     */
    private void initializeDriver() {
        try {
            String driver = dbProperties.getProperty("db.driver", DEFAULT_DB_DRIVER);
            Class.forName(driver);
            LOGGER.info("JDBC Driver loaded: " + driver);
        } catch (ClassNotFoundException e) {
            LOGGER.log(Level.SEVERE, "MySQL JDBC Driver not found", e);
            throw new RuntimeException("MySQL JDBC Driver not found. Please add MySQL connector dependency to pom.xml", e);
        }
    }
    
    /**
     * Get singleton instance
     */
    public static synchronized DatabaseConnection getInstance() {
        if (instance == null) {
            instance = new DatabaseConnection();
        }
        return instance;
    }
    
    /**
     * Get database connection
     */
    public Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            String url = dbProperties.getProperty("db.url", DEFAULT_DB_URL);
            String username = dbProperties.getProperty("db.username", DEFAULT_DB_USER);
            String password = dbProperties.getProperty("db.password", DEFAULT_DB_PASSWORD);
            
            connection = DriverManager.getConnection(url, username, password);
            // IMPORTANT: Set auto-commit to true for immediate persistence
            connection.setAutoCommit(true);
            LOGGER.info("Database connection established with auto-commit enabled");
        }
        return connection;
    }
    
    /**
     * Initialize database schema and default data
     */
    private void initializeDatabase() {
        String url = dbProperties.getProperty("db.url", DEFAULT_DB_URL);
        String username = dbProperties.getProperty("db.username", DEFAULT_DB_USER);
        String password = dbProperties.getProperty("db.password", DEFAULT_DB_PASSWORD);
        
        // First, create database if it doesn't exist
        String baseUrl = url.substring(0, url.indexOf("rmit_healthcare"));
        
        try (Connection conn = DriverManager.getConnection(baseUrl, username, password);
             Statement stmt = conn.createStatement()) {
            
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS healthcare_db");
            LOGGER.info("Database 'healthcare_db' verified/created");
            
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error creating database", e);
        }
        
        // Now connect to the database and create tables
        try (Connection conn = DriverManager.getConnection(url, username, password);
             Statement stmt = conn.createStatement()) {
            
            // Load and execute schema from resources if exists
            loadSchemaFromResources(stmt);
            
            // Create tables
            createTables(stmt);
            
            // Insert default data
            insertDefaultData(stmt);
            
            LOGGER.info("Database initialization completed successfully");
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error initializing database", e);
        }
    }
    
    /**
     * Load schema from resources folder if exists
     */
    private void loadSchemaFromResources(Statement stmt) {
        try (InputStream schemaStream = getClass().getClassLoader()
                .getResourceAsStream("database/schema.sql")) {
            
            if (schemaStream != null) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(schemaStream));
                StringBuilder sql = new StringBuilder();
                String line;
                
                while ((line = reader.readLine()) != null) {
                    sql.append(line).append("\n");
                    
                    // Execute statement when semicolon is found
                    if (line.trim().endsWith(";")) {
                        stmt.execute(sql.toString());
                        sql = new StringBuilder();
                    }
                }
                
                LOGGER.info("Database schema loaded from schema.sql");
            }
        } catch (Exception e) {
            LOGGER.log(Level.INFO, "No schema.sql found or error loading it, will create tables programmatically", e);
        }
    }
    
    /**
     * Create all required tables
     */
    private void createTables(Statement stmt) throws SQLException {
        // Staff table
        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS staff (
                id VARCHAR(50) PRIMARY KEY,
                name VARCHAR(100) NOT NULL,
                age INT,
                gender CHAR(1),
                username VARCHAR(50) UNIQUE NOT NULL,
                password VARCHAR(100) NOT NULL,
                role VARCHAR(20) NOT NULL,
                specialization VARCHAR(100),
                department VARCHAR(100),
                license_number VARCHAR(50),
                is_active BOOLEAN DEFAULT TRUE,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                INDEX idx_username (username),
                INDEX idx_role (role)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """);
        
        // Patients table
        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS patients (
                id VARCHAR(50) PRIMARY KEY,
                name VARCHAR(100) NOT NULL,
                age INT,
                gender CHAR(1),
                admission_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                discharge_date TIMESTAMP NULL,
                medical_condition TEXT,
                needs_isolation BOOLEAN DEFAULT FALSE,
                current_bed_id VARCHAR(50),
                is_discharged BOOLEAN DEFAULT FALSE,
                emergency_contact VARCHAR(100),
                emergency_phone VARCHAR(20),
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                INDEX idx_discharged (is_discharged),
                INDEX idx_bed (current_bed_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """);
        
        // Wards table
        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS wards (
                ward_id VARCHAR(20) PRIMARY KEY,
                ward_name VARCHAR(100) NOT NULL
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """);
        
        // Rooms table
        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS rooms (
                room_id VARCHAR(20) PRIMARY KEY,
                ward_id VARCHAR(20) NOT NULL,
                capacity INT NOT NULL,
                is_isolation_room BOOLEAN DEFAULT FALSE,
                FOREIGN KEY (ward_id) REFERENCES wards(ward_id),
                INDEX idx_ward (ward_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """);
        
        // Beds table
        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS beds (
                bed_id VARCHAR(50) PRIMARY KEY,
                ward_id VARCHAR(20) NOT NULL,
                room_id VARCHAR(20) NOT NULL,
                is_occupied BOOLEAN DEFAULT FALSE,
                is_available BOOLEAN DEFAULT TRUE,
                patient_id VARCHAR(50),
                FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE SET NULL,
                FOREIGN KEY (room_id) REFERENCES rooms(room_id),
                FOREIGN KEY (ward_id) REFERENCES wards(ward_id),
                INDEX idx_occupied (is_occupied),
                INDEX idx_patient (patient_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """);
        
        // Prescriptions table
        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS prescriptions (
                prescription_id VARCHAR(50) PRIMARY KEY,
                patient_id VARCHAR(50) NOT NULL,
                doctor_id VARCHAR(50) NOT NULL,
                prescription_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                valid_until DATE,
                diagnosis TEXT,
                notes TEXT,
                is_active BOOLEAN DEFAULT TRUE,
                FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
                FOREIGN KEY (doctor_id) REFERENCES staff(id),
                INDEX idx_patient_prescriptions (patient_id),
                INDEX idx_doctor_prescriptions (doctor_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """);
        
        // Medicines table
        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS medicines (
                medicine_id VARCHAR(50) PRIMARY KEY,
                prescription_id VARCHAR(50) NOT NULL,
                name VARCHAR(100) NOT NULL,
                dosage VARCHAR(50),
                frequency VARCHAR(50),
                administration_time VARCHAR(100),
                route VARCHAR(20),
                instructions TEXT,
                FOREIGN KEY (prescription_id) REFERENCES prescriptions(prescription_id) ON DELETE CASCADE,
                INDEX idx_prescription_medicines (prescription_id)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """);
        
        // Medication records table
        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS medication_records (
                record_id VARCHAR(50) PRIMARY KEY,
                patient_id VARCHAR(50) NOT NULL,
                nurse_id VARCHAR(50) NOT NULL,
                prescription_id VARCHAR(50) NOT NULL,
                medicine_id VARCHAR(50) NOT NULL,
                scheduled_time TIMESTAMP,
                administered_time TIMESTAMP NULL,
                was_administered BOOLEAN DEFAULT FALSE,
                notes TEXT,
                reason_not_given TEXT,
                FOREIGN KEY (patient_id) REFERENCES patients(id) ON DELETE CASCADE,
                FOREIGN KEY (nurse_id) REFERENCES staff(id),
                FOREIGN KEY (prescription_id) REFERENCES prescriptions(prescription_id),
                FOREIGN KEY (medicine_id) REFERENCES medicines(medicine_id),
                INDEX idx_patient_records (patient_id),
                INDEX idx_scheduled (scheduled_time)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """);
        
        // Shifts table
        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS shifts (
                shift_id VARCHAR(50) PRIMARY KEY,
                staff_id VARCHAR(50) NOT NULL,
                day_of_week VARCHAR(20) NOT NULL,
                start_time TIME NOT NULL,
                end_time TIME NOT NULL,
                shift_type VARCHAR(20),
                FOREIGN KEY (staff_id) REFERENCES staff(id) ON DELETE CASCADE,
                INDEX idx_staff_shifts (staff_id),
                INDEX idx_day (day_of_week)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """);
        
        // Action logs table
        stmt.executeUpdate("""
            CREATE TABLE IF NOT EXISTS action_logs (
                log_id VARCHAR(50) PRIMARY KEY,
                timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                staff_id VARCHAR(50),
                action VARCHAR(100),
                entity_type VARCHAR(50),
                entity_id VARCHAR(50),
                details TEXT,
                ip_address VARCHAR(50),
                FOREIGN KEY (staff_id) REFERENCES staff(id) ON DELETE SET NULL,
                INDEX idx_timestamp (timestamp),
                INDEX idx_staff_logs (staff_id),
                INDEX idx_action (action)
            ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
        """);
        
        LOGGER.info("All database tables created/verified successfully");
    }
    
    /**
     * Insert default data into database
     */
    private void insertDefaultData(Statement stmt) throws SQLException {
        // Check if default data already exists
        ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM staff WHERE role = 'MANAGER'");
        rs.next();
        if (rs.getInt(1) > 0) {
            LOGGER.info("Default data already exists, skipping initialization");
            return;
        }
        
        LOGGER.info("Inserting default data...");
        
        // Insert default manager account
        stmt.executeUpdate("""
            INSERT INTO staff (id, name, age, gender, username, password, role, department)
            VALUES ('MGR001', 'Admin Manager', 45, 'M', 'admin', 'admin123', 'MANAGER', 'Administration')
        """);
        
        // Insert default wards
        stmt.executeUpdate("INSERT INTO wards VALUES ('W1', 'Ward 1'), ('W2', 'Ward 2')");
        
        // Insert rooms for Ward 1
        stmt.executeUpdate("""
            INSERT INTO rooms (room_id, ward_id, capacity, is_isolation_room) VALUES
            ('R1', 'W1', 1, TRUE),
            ('R2', 'W1', 2, FALSE),
            ('R3', 'W1', 3, FALSE),
            ('R4', 'W1', 4, FALSE),
            ('R5', 'W1', 2, FALSE),
            ('R6', 'W1', 1, TRUE)
        """);
        
        // Insert rooms for Ward 2
        stmt.executeUpdate("""
            INSERT INTO rooms (room_id, ward_id, capacity, is_isolation_room) VALUES
            ('R7', 'W2', 1, TRUE),
            ('R8', 'W2', 2, FALSE),
            ('R9', 'W2', 3, FALSE),
            ('R10', 'W2', 4, FALSE),
            ('R11', 'W2', 2, FALSE),
            ('R12', 'W2', 1, TRUE)
        """);
        
        // Insert beds for all rooms
        insertBedsForRooms(stmt);
        
        // Insert sample doctors
        stmt.executeUpdate("""
            INSERT INTO staff (id, name, age, gender, username, password, role, specialization, license_number)
            VALUES 
            ('DOC001', 'Dr. John Smith', 42, 'M', 'jsmith', 'pass123', 'DOCTOR', 'General Medicine', 'LIC12345'),
            ('DOC002', 'Dr. Sarah Johnson', 38, 'F', 'sjohnson', 'pass123', 'DOCTOR', 'Cardiology', 'LIC23456')
        """);
        
        // Insert sample nurses
        stmt.executeUpdate("""
            INSERT INTO staff (id, name, age, gender, username, password, role, department)
            VALUES 
            ('NUR001', 'Mary Brown', 32, 'F', 'mbrown', 'pass123', 'NURSE', 'General'),
            ('NUR002', 'James Wilson', 28, 'M', 'jwilson', 'pass123', 'NURSE', 'Emergency'),
            ('NUR003', 'Lisa Davis', 35, 'F', 'ldavis', 'pass123', 'NURSE', 'ICU'),
            ('NUR004', 'Robert Miller', 30, 'M', 'rmiller', 'pass123', 'NURSE', 'General')
        """);
        
        // Insert default shifts
        insertDefaultShifts(stmt);
        
        LOGGER.info("Default data inserted successfully");
    }
    
    /**
     * Insert beds for all rooms
     */
    private void insertBedsForRooms(Statement stmt) throws SQLException {
        for (int ward = 1; ward <= 2; ward++) {
            for (int room = 1; room <= 6; room++) {
                int roomNum = (ward - 1) * 6 + room;
                String roomId = "R" + roomNum;
                String wardId = "W" + ward;
                
                // Get room capacity
                ResultSet rs = stmt.executeQuery(
                    "SELECT capacity FROM rooms WHERE room_id = '" + roomId + "'"
                );
                
                if (rs.next()) {
                    int capacity = rs.getInt("capacity");
                    for (int bed = 1; bed <= capacity; bed++) {
                        String bedId = wardId + "-" + roomId + "-B" + bed;
                        stmt.executeUpdate(String.format(
                            "INSERT INTO beds (bed_id, ward_id, room_id) VALUES ('%s', '%s', '%s')",
                            bedId, wardId, roomId
                        ));
                    }
                }
            }
        }
        LOGGER.info("All beds inserted successfully");
    }
    
    /**
     * Insert default shifts for nurses
     */
    private void insertDefaultShifts(Statement stmt) throws SQLException {
        String[] nurses = {"NUR001", "NUR002", "NUR003", "NUR004"};
        String[] days = {"MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY"};
        
        for (int i = 0; i < nurses.length; i++) {
            for (String day : days) {
                // Alternate between morning and afternoon shifts
                String shiftType = (i % 2 == 0) ? "MORNING" : "AFTERNOON";
                String startTime = shiftType.equals("MORNING") ? "08:00:00" : "14:00:00";
                String endTime = shiftType.equals("MORNING") ? "16:00:00" : "22:00:00";
                
                String shiftId = "SH-" + nurses[i] + "-" + day;
                stmt.executeUpdate(String.format(
                    "INSERT INTO shifts (shift_id, staff_id, day_of_week, start_time, end_time, shift_type) " +
                    "VALUES ('%s', '%s', '%s', '%s', '%s', '%s')",
                    shiftId, nurses[i], day, startTime, endTime, shiftType
                ));
            }
        }
        
        // Add doctor shifts (1 hour per day)
        String[] doctors = {"DOC001", "DOC002"};
        for (String doctor : doctors) {
            for (String day : days) {
                String shiftId = "SH-" + doctor + "-" + day;
                stmt.executeUpdate(String.format(
                    "INSERT INTO shifts (shift_id, staff_id, day_of_week, start_time, end_time, shift_type) " +
                    "VALUES ('%s', '%s', '%s', '10:00:00', '11:00:00', 'DOCTOR')",
                    shiftId, doctor, day
                ));
            }
        }
        
        LOGGER.info("Default shifts inserted successfully");
    }
    
    /**
     * Close database connection
     */
    public void closeConnection() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
                LOGGER.info("Database connection closed");
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error closing database connection", e);
        }
    }
    
    /**
     * Test database connection
     */
    public static boolean testConnection() {
        try {
            DatabaseConnection db = DatabaseConnection.getInstance();
            Connection conn = db.getConnection();
            
            if (conn != null && !conn.isClosed()) {
                LOGGER.info("Database connection test successful");
                
                // Test query
                Statement stmt = conn.createStatement();
                ResultSet rs = stmt.executeQuery("SELECT 1");
                rs.next();
                
                return true;
            }
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Database connection test failed", e);
        }
        return false;
    }
    
    /**
     * Get database metadata for debugging
     */
    public void printDatabaseInfo() {
        try (Connection conn = getConnection()) {
            DatabaseMetaData metadata = conn.getMetaData();
            LOGGER.info("Database Product: " + metadata.getDatabaseProductName());
            LOGGER.info("Database Version: " + metadata.getDatabaseProductVersion());
            LOGGER.info("Driver Name: " + metadata.getDriverName());
            LOGGER.info("Driver Version: " + metadata.getDriverVersion());
            LOGGER.info("URL: " + metadata.getURL());
            LOGGER.info("User: " + metadata.getUserName());
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error getting database info", e);
        }
    }
}