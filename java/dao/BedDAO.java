package com.rmit.healthcare.dao;

import com.rmit.healthcare.model.*;
import java.sql.*;
import java.util.*;
import java.util.logging.Logger;

public class BedDAO {
    private static final Logger LOGGER = Logger.getLogger(BedDAO.class.getName());
    private DatabaseConnection dbConnection;
    private PatientDAO patientDAO;
    
    public BedDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
        this.patientDAO = new PatientDAO();
    }
    
    /**
     * Get all beds from database
     */
    public List<Bed> getAllBeds() throws SQLException {
        List<Bed> beds = new ArrayList<>();
        // First, let's check what columns actually exist
        String query = "SELECT b.*, r.* " +
                      "FROM beds b " +
                      "JOIN rooms r ON b.room_id = r.room_id " +
                      "ORDER BY r.ward_id, b.room_id, b.bed_id";
        
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                String bedId = rs.getString("bed_id");
                String roomId = rs.getString("room_id");
                String wardId = rs.getString("ward_id");
                
                Bed bed = new Bed(bedId, roomId, wardId);
                
                // Check for occupied status
                try {
                    boolean isOccupied = rs.getBoolean("is_occupied");
                    if (isOccupied) {
                        String patientId = rs.getString("patient_id");
                        if (patientId != null) {
                            try {
                                Patient patient = patientDAO.getById(patientId);
                                if (patient != null) {
                                    bed.assignPatient(patient);
                                }
                            } catch (Exception e) {
                                LOGGER.warning("Could not load patient " + patientId);
                            }
                        }
                    }
                } catch (SQLException e) {
                    // is_occupied column might not exist
                }
                
                // Check for available status
                try {
                    boolean isAvailable = rs.getBoolean("is_available");
                    bed.setAvailable(isAvailable);
                } catch (SQLException e) {
                    // is_available column might not exist
                    bed.setAvailable(true);
                }
                
                beds.add(bed);
            }
        }
        LOGGER.info("Retrieved " + beds.size() + " beds from database");
        return beds;
    }
    
    /**
     * Get beds by ward ID
     */
    public List<Bed> getBedsByWard(String wardId) throws SQLException {
        List<Bed> beds = new ArrayList<>();
        String query = "SELECT b.*, r.ward_id " +
                      "FROM beds b " +
                      "JOIN rooms r ON b.room_id = r.room_id " +
                      "WHERE r.ward_id = ? " +
                      "ORDER BY b.room_id, b.bed_id";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, wardId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                String bedId = rs.getString("bed_id");
                String roomId = rs.getString("room_id");
                
                Bed bed = new Bed(bedId, roomId, wardId);
                
                try {
                    boolean isOccupied = rs.getBoolean("is_occupied");
                    if (isOccupied) {
                        String patientId = rs.getString("patient_id");
                        if (patientId != null) {
                            Patient patient = patientDAO.getById(patientId);
                            if (patient != null) {
                                bed.assignPatient(patient);
                            }
                        }
                    }
                } catch (SQLException e) {
                    // Handle missing columns
                }
                
                beds.add(bed);
            }
        }
        return beds;
    }
    
    /**
     * Get available beds
     */
    public List<Bed> getAvailableBeds() throws SQLException {
        List<Bed> beds = new ArrayList<>();
        String query = "SELECT b.*, r.ward_id " +
                      "FROM beds b " +
                      "JOIN rooms r ON b.room_id = r.room_id " +
                      "WHERE b.is_occupied = FALSE AND b.is_available = TRUE";
        
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                String bedId = rs.getString("bed_id");
                String roomId = rs.getString("room_id");
                String wardId = rs.getString("ward_id");
                
                Bed bed = new Bed(bedId, roomId, wardId);
                bed.setAvailable(true);
                beds.add(bed);
            }
        }
        LOGGER.info("Found " + beds.size() + " available beds");
        return beds;
    }
    
    /**
     * Get bed by ID
     */
    public Bed getBedById(String bedId) throws SQLException {
        String query = "SELECT b.*, r.ward_id " +
                      "FROM beds b " +
                      "JOIN rooms r ON b.room_id = r.room_id " +
                      "WHERE b.bed_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, bedId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                String roomId = rs.getString("room_id");
                String wardId = rs.getString("ward_id");
                
                Bed bed = new Bed(bedId, roomId, wardId);
                
                try {
                    boolean isOccupied = rs.getBoolean("is_occupied");
                    if (isOccupied) {
                        String patientId = rs.getString("patient_id");
                        if (patientId != null) {
                            Patient patient = patientDAO.getById(patientId);
                            if (patient != null) {
                                bed.assignPatient(patient);
                            }
                        }
                    }
                } catch (SQLException e) {
                    // Handle missing columns
                }
                
                try {
                    boolean isAvailable = rs.getBoolean("is_available");
                    bed.setAvailable(isAvailable);
                } catch (SQLException e) {
                    bed.setAvailable(true);
                }
                
                return bed;
            }
        }
        return null;
    }
    
    /**
     * Get bed by ID (int version)
     */
    public Bed getBedById(int bedId) throws SQLException {
        return getBedById(String.valueOf(bedId));
    }
    
    /**
     * Assign patient to bed
     */
    public boolean assignPatientToBed(String patientId, String bedId) throws SQLException {
        Connection conn = null;
        try {
            conn = dbConnection.getConnection();
            conn.setAutoCommit(false);
            
            // Check if bed is available
            PreparedStatement checkStmt = conn.prepareStatement(
                "SELECT is_occupied, is_available FROM beds WHERE bed_id = ?"
            );
            checkStmt.setString(1, bedId);
            ResultSet rs = checkStmt.executeQuery();
            
            if (!rs.next() || rs.getBoolean("is_occupied") || !rs.getBoolean("is_available")) {
                conn.rollback();
                LOGGER.warning("Bed " + bedId + " is not available");
                return false;
            }
            
            // Update bed
            PreparedStatement bedStmt = conn.prepareStatement(
                "UPDATE beds SET is_occupied = TRUE, patient_id = ? WHERE bed_id = ?"
            );
            bedStmt.setString(1, patientId);
            bedStmt.setString(2, bedId);
            bedStmt.executeUpdate();
            
            // Update patient
            PreparedStatement patientStmt = conn.prepareStatement(
                "UPDATE patients SET current_bed_id = ? WHERE id = ?"
            );
            patientStmt.setString(1, bedId);
            patientStmt.setString(2, patientId);
            patientStmt.executeUpdate();
            
            conn.commit();
            LOGGER.info("Patient " + patientId + " assigned to bed " + bedId);
            return true;
            
        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            LOGGER.severe("Error assigning patient to bed: " + e.getMessage());
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }
    
    /**
     * Release bed
     */
    public boolean releaseBed(String bedId) throws SQLException {
        Connection conn = null;
        try {
            conn = dbConnection.getConnection();
            conn.setAutoCommit(false);
            
            // Get patient ID from bed
            PreparedStatement getPatientStmt = conn.prepareStatement(
                "SELECT patient_id FROM beds WHERE bed_id = ?"
            );
            getPatientStmt.setString(1, bedId);
            ResultSet rs = getPatientStmt.executeQuery();
            
            String patientId = null;
            if (rs.next()) {
                patientId = rs.getString("patient_id");
            }
            
            // Update bed
            PreparedStatement bedStmt = conn.prepareStatement(
                "UPDATE beds SET is_occupied = FALSE, patient_id = NULL WHERE bed_id = ?"
            );
            bedStmt.setString(1, bedId);
            bedStmt.executeUpdate();
            
            // Update patient if exists
            if (patientId != null) {
                PreparedStatement patientStmt = conn.prepareStatement(
                    "UPDATE patients SET current_bed_id = NULL WHERE id = ?"
                );
                patientStmt.setString(1, patientId);
                patientStmt.executeUpdate();
            }
            
            conn.commit();
            LOGGER.info("Bed " + bedId + " released");
            return true;
            
        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            LOGGER.severe("Error releasing bed: " + e.getMessage());
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }
    
    /**
     * Transfer patient between beds
     */
    public boolean transferPatient(String patientId, String fromBedId, String toBedId) 
            throws SQLException {
        Connection conn = null;
        try {
            conn = dbConnection.getConnection();
            conn.setAutoCommit(false);
            
            // Release current bed
            releaseBed(fromBedId);
            
            // Assign to new bed  
            assignPatientToBed(patientId, toBedId);
            
            conn.commit();
            LOGGER.info("Patient " + patientId + " transferred from bed " + 
                       fromBedId + " to bed " + toBedId);
            return true;
            
        } catch (SQLException e) {
            if (conn != null) {
                conn.rollback();
            }
            LOGGER.severe("Error transferring patient: " + e.getMessage());
            throw e;
        } finally {
            if (conn != null) {
                conn.setAutoCommit(true);
                conn.close();
            }
        }
    }
    
    /**
     * Get all wards with their rooms and beds
     */
    public List<Ward> getWardsWithRooms() throws SQLException {
        List<Ward> wardList = new ArrayList<>();
        Map<String, Ward> wardMap = new HashMap<>();
        Map<String, Room> roomMap = new HashMap<>();
        
        // Get all wards - using ward_id as primary key
        String wardQuery = "SELECT * FROM wards ORDER BY ward_name";
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(wardQuery)) {
            
            while (rs.next()) {
                String wardId = rs.getString("ward_id");
                String wardName = rs.getString("ward_name");
                
                Ward ward = new Ward();
                ward.setWardId(wardId);
                ward.setWardName(wardName);
                
                // Try to get ward_type if it exists
                try {
                    String wardType = rs.getString("ward_type");
                    ward.setWardType(wardType);
                } catch (SQLException e) {
                    ward.setWardType("GENERAL");
                }
                
                wardMap.put(wardId, ward);
                wardList.add(ward);
            }
        }
        
        // Get all rooms
        String roomQuery = "SELECT * FROM rooms ORDER BY ward_id, room_id";
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(roomQuery)) {
            
            while (rs.next()) {
                String roomId = rs.getString("room_id");
                String wardId = rs.getString("ward_id");
                
                // Try to get capacity
                int capacity = 1;
                try {
                    capacity = rs.getInt("capacity");
                } catch (SQLException e1) {
                    try {
                        capacity = rs.getInt("bed_count");
                    } catch (SQLException e2) {
                        capacity = 1;
                    }
                }
                
                Room room = new Room(roomId, wardId, capacity);
                roomMap.put(roomId, room);
                
                Ward ward = wardMap.get(wardId);
                if (ward != null) {
                    ward.addRoom(room);
                }
            }
        }
        
        // Get all beds and assign to rooms
        try {
            List<Bed> allBeds = getAllBeds();
            for (Bed bed : allBeds) {
                Room room = roomMap.get(bed.getRoomId());
                if (room != null) {
                    // Update room's bed if occupied
                    if (bed.isOccupied()) {
                        for (Bed roomBed : room.getBeds()) {
                            if (roomBed.getBedId().equals(bed.getBedId())) {
                                roomBed.assignPatient(bed.getOccupant());
                                break;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.warning("Error loading beds into rooms: " + e.getMessage());
        }
        
        LOGGER.info("Loaded " + wardList.size() + " wards with rooms");
        return wardList;
    }
    
    /**
     * Update bed status
     */
    public boolean updateBedStatus(int bedId, String status, Integer patientId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        
        try {
            conn = dbConnection.getConnection();
            String query = "UPDATE beds SET is_occupied = ?, patient_id = ? WHERE bed_id = ?";
            pstmt = conn.prepareStatement(query);
            pstmt.setBoolean(1, "OCCUPIED".equals(status));
            
            if (patientId != null) {
                pstmt.setInt(2, patientId);
            } else {
                pstmt.setNull(2, Types.INTEGER);
            }
            
            pstmt.setString(3, String.valueOf(bedId));
            
            int rowsAffected = pstmt.executeUpdate();
            boolean success = rowsAffected > 0;
            
            if (success) {
                LOGGER.info("Updated bed " + bedId + " status to " + status);
            }
            
            return success;
            
        } catch (SQLException e) {
            LOGGER.severe("Error updating bed status: " + e.getMessage());
            throw e;
        } finally {
            closeStatement(pstmt);
            closeConnection(conn);
        }
    }
    
    // Helper methods for resource cleanup
    private void closeResultSet(ResultSet rs) {
        if (rs != null) {
            try {
                rs.close();
            } catch (SQLException e) {
                LOGGER.warning("Error closing ResultSet: " + e.getMessage());
            }
        }
    }
    
    private void closeStatement(Statement stmt) {
        if (stmt != null) {
            try {
                stmt.close();
            } catch (SQLException e) {
                LOGGER.warning("Error closing Statement: " + e.getMessage());
            }
        }
    }
    
    private void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                conn.close();
            } catch (SQLException e) {
                LOGGER.warning("Error closing Connection: " + e.getMessage());
            }
        }
    }
}