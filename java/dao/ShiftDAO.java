package com.rmit.healthcare.dao;

import com.rmit.healthcare.model.Shift;
import java.sql.*;
import java.time.*;
import java.util.*;

/**
 * Data Access Object for Shift operations.
 */
public class ShiftDAO {
    private DatabaseConnection dbConnection;
    
    public ShiftDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    /**
     * Add a new shift
     */
    public boolean addShift(Shift shift) throws SQLException {
        String query = "INSERT INTO shifts (shift_id, staff_id, day_of_week, start_time, end_time, shift_type) " +
                      "VALUES (?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, shift.getShiftId());
            stmt.setString(2, shift.getStaffId());
            stmt.setString(3, shift.getDayOfWeek().toString());
            stmt.setTime(4, Time.valueOf(shift.getStartTime()));
            stmt.setTime(5, Time.valueOf(shift.getEndTime()));
            stmt.setString(6, shift.getShiftType());
            
            int result = stmt.executeUpdate();
            return result > 0;
        }
    }
    
    /**
     * Remove a shift
     */
    public boolean removeShift(String shiftId) throws SQLException {
        String query = "DELETE FROM shifts WHERE shift_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, shiftId);
            int result = stmt.executeUpdate();
            return result > 0;
        }
    }
    
    /**
     * Delete a shift (alias for removeShift - needed by ShiftManagementService)
     */
    public boolean deleteShift(String shiftId) throws SQLException {
        return removeShift(shiftId);
    }
    
    /**
     * Update an existing shift (needed by ShiftManagementService)
     */
    public boolean updateShift(Shift shift) throws SQLException {
        String query = "UPDATE shifts SET staff_id = ?, day_of_week = ?, start_time = ?, " +
                      "end_time = ?, shift_type = ? WHERE shift_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, shift.getStaffId());
            stmt.setString(2, shift.getDayOfWeek().toString());
            stmt.setTime(3, Time.valueOf(shift.getStartTime()));
            stmt.setTime(4, Time.valueOf(shift.getEndTime()));
            stmt.setString(5, shift.getShiftType());
            stmt.setString(6, shift.getShiftId());
            
            int result = stmt.executeUpdate();
            return result > 0;
        }
    }
    
    /**
     * Get shift by ID
     */
    public Shift getShiftById(String shiftId) throws SQLException {
        String query = "SELECT * FROM shifts WHERE shift_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, shiftId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToShift(rs);
            }
        }
        return null;
    }
    
    /**
     * Get all shifts for a staff member
     */
    public List<Shift> getShiftsByStaffId(String staffId) throws SQLException {
        List<Shift> shifts = new ArrayList<>();
        String query = "SELECT * FROM shifts WHERE staff_id = ? ORDER BY " +
                      "FIELD(day_of_week, 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'), " +
                      "start_time";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staffId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                shifts.add(mapResultSetToShift(rs));
            }
        }
        return shifts;
    }
    
    /**
     * Get all shifts
     */
    public List<Shift> getAllShifts() throws SQLException {
        List<Shift> shifts = new ArrayList<>();
        String query = "SELECT * FROM shifts ORDER BY " +
                      "FIELD(day_of_week, 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'), " +
                      "start_time";
        
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                shifts.add(mapResultSetToShift(rs));
            }
        }
        return shifts;
    }
    
    /**
     * Get shifts by day of week
     */
    public List<Shift> getShiftsByDay(DayOfWeek day) throws SQLException {
        List<Shift> shifts = new ArrayList<>();
        String query = "SELECT * FROM shifts WHERE day_of_week = ? ORDER BY start_time";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, day.toString());
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                shifts.add(mapResultSetToShift(rs));
            }
        }
        return shifts;
    }
    
    /**
     * Get all shifts for a specific staff type (via staff table join)
     */
    public List<Shift> getShiftsByStaffType(String staffType) throws SQLException {
        List<Shift> shifts = new ArrayList<>();
        String query = "SELECT s.* FROM shifts s " +
                      "JOIN staff st ON s.staff_id = st.id " +
                      "WHERE st.role = ? " +
                      "ORDER BY FIELD(s.day_of_week, 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'), " +
                      "s.start_time";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staffType);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                shifts.add(mapResultSetToShift(rs));
            }
        }
        return shifts;
    }
    
    /**
     * Get total hours for a staff member on a specific day
     */
    public double getDayHours(String staffId, DayOfWeek day) throws SQLException {
        String query = "SELECT SUM(TIMESTAMPDIFF(MINUTE, start_time, end_time) / 60.0) AS total_hours " +
                      "FROM shifts WHERE staff_id = ? AND day_of_week = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staffId);
            stmt.setString(2, day.toString());
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("total_hours");
            }
        }
        return 0.0;
    }
    
    /**
     * Get weekly hours for a staff member
     */
    public double getWeeklyHours(String staffId) throws SQLException {
        String query = "SELECT SUM(TIMESTAMPDIFF(MINUTE, start_time, end_time) / 60.0) AS weekly_hours " +
                      "FROM shifts WHERE staff_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staffId);
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getDouble("weekly_hours");
            }
        }
        return 0.0;
    }
    
    /**
     * Check for overlapping shifts
     */
    public boolean hasOverlappingShift(String staffId, DayOfWeek day, LocalTime startTime, LocalTime endTime) 
            throws SQLException {
        String query = "SELECT COUNT(*) AS count FROM shifts " +
                      "WHERE staff_id = ? AND day_of_week = ? " +
                      "AND ((start_time <= ? AND end_time > ?) " +
                      "OR (start_time < ? AND end_time >= ?) " +
                      "OR (start_time >= ? AND end_time <= ?))";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staffId);
            stmt.setString(2, day.toString());
            
            Time startTimeSQL = Time.valueOf(startTime);
            Time endTimeSQL = Time.valueOf(endTime);
            
            stmt.setTime(3, startTimeSQL);
            stmt.setTime(4, startTimeSQL);
            stmt.setTime(5, endTimeSQL);
            stmt.setTime(6, endTimeSQL);
            stmt.setTime(7, startTimeSQL);
            stmt.setTime(8, endTimeSQL);
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("count") > 0;
            }
        }
        return false;
    }
    
    /**
     * Clear all shifts for a staff member
     */
    public boolean clearStaffShifts(String staffId) throws SQLException {
        String query = "DELETE FROM shifts WHERE staff_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staffId);
            int result = stmt.executeUpdate();
            return result > 0;
        }
    }
    
    /**
     * Get number of shifts for a specific type on a given day
     */
    public int getShiftCountByTypeAndDay(String shiftType, DayOfWeek day) throws SQLException {
        String query = "SELECT COUNT(*) AS count FROM shifts WHERE shift_type = ? AND day_of_week = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, shiftType);
            stmt.setString(2, day.toString());
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("count");
            }
        }
        return 0;
    }
    
    /**
     * Map ResultSet to Shift object
     */
    private Shift mapResultSetToShift(ResultSet rs) throws SQLException {
        String shiftId = rs.getString("shift_id");
        String staffId = rs.getString("staff_id");
        DayOfWeek dayOfWeek = DayOfWeek.valueOf(rs.getString("day_of_week"));
        LocalTime startTime = rs.getTime("start_time").toLocalTime();
        LocalTime endTime = rs.getTime("end_time").toLocalTime();
        String shiftType = rs.getString("shift_type");
        
        return new Shift(shiftId, staffId, dayOfWeek, startTime, endTime, shiftType);
    }
    
    
}