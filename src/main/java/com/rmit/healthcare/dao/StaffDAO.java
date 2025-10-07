// ============= StaffDAO.java =============
package com.rmit.healthcare.dao;

import com.rmit.healthcare.model.*;
import java.sql.*;
import java.util.*;

/**
 * Data Access Object for Staff operations.
 * Design Decision: DAO pattern for database abstraction and separation of concerns.
 */
public class StaffDAO {
    private DatabaseConnection dbConnection;
    
    public StaffDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    public Staff authenticate(String username, String password) throws SQLException {
        String query = "SELECT * FROM staff WHERE username = ? AND password = ? AND is_active = TRUE";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, username);
            stmt.setString(2, password);
            
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return mapResultSetToStaff(rs);
            }
        }
        return null;
    }
    
    public Staff getById(String staffId) throws SQLException {
        String query = "SELECT * FROM staff WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staffId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToStaff(rs);
            }
        }
        return null;
    }
    
    public List<Staff> getAllStaff() throws SQLException {
        List<Staff> staffList = new ArrayList<>();
        String query = "SELECT * FROM staff WHERE is_active = TRUE";
        
        try (Connection conn = dbConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            while (rs.next()) {
                staffList.add(mapResultSetToStaff(rs));
            }
        }
        return staffList;
    }
    
    public List<Staff> getStaffByRole(String role) throws SQLException {
        List<Staff> staffList = new ArrayList<>();
        String query = "SELECT * FROM staff WHERE role = ? AND is_active = TRUE";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, role);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                staffList.add(mapResultSetToStaff(rs));
            }
        }
        return staffList;
    }
    
    public boolean addStaff(Staff staff) throws SQLException {
        String query = """
            INSERT INTO staff (id, name, age, gender, username, password, role, 
                             specialization, department, license_number, is_active)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, TRUE)
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staff.getId());
            stmt.setString(2, staff.getName());
            stmt.setInt(3, staff.getAge());
            stmt.setString(4, staff.getGender());
            stmt.setString(5, staff.getUsername());
            stmt.setString(6, staff.getPassword());
            stmt.setString(7, staff.getRole());
            
            if (staff instanceof Doctor) {
                Doctor doc = (Doctor) staff;
                stmt.setString(8, doc.getSpecialization());
                stmt.setString(9, null);
                stmt.setString(10, doc.getLicenseNumber());
            } else if (staff instanceof Nurse) {
                Nurse nurse = (Nurse) staff;
                stmt.setString(8, null);
                stmt.setString(9, nurse.getDepartment());
                stmt.setString(10, null);
            } else if (staff instanceof Manager) {
                Manager mgr = (Manager) staff;
                stmt.setString(8, null);
                stmt.setString(9, mgr.getDepartment());
                stmt.setString(10, null);
            } else {
                stmt.setString(8, null);
                stmt.setString(9, null);
                stmt.setString(10, null);
            }
            
            int result = stmt.executeUpdate();
            // No conn.commit() needed when autocommit is true
            return result > 0;
        }
    }

    // Similarly update the updateStaff method:
    public boolean updateStaff(Staff staff) throws SQLException {
        String query = """
            UPDATE staff SET name = ?, age = ?, gender = ?, password = ?, 
                           specialization = ?, department = ?, license_number = ?
            WHERE id = ?
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staff.getName());
            stmt.setInt(2, staff.getAge());
            stmt.setString(3, staff.getGender());
            stmt.setString(4, staff.getPassword());
            
            if (staff instanceof Doctor) {
                Doctor doc = (Doctor) staff;
                stmt.setString(5, doc.getSpecialization());
                stmt.setString(6, null);
                stmt.setString(7, doc.getLicenseNumber());
            } else if (staff instanceof Nurse) {
                Nurse nurse = (Nurse) staff;
                stmt.setString(5, null);
                stmt.setString(6, nurse.getDepartment());
                stmt.setString(7, null);
            } else if (staff instanceof Manager) {
                Manager mgr = (Manager) staff;
                stmt.setString(5, null);
                stmt.setString(6, mgr.getDepartment());
                stmt.setString(7, null);
            } else {
                stmt.setString(5, null);
                stmt.setString(6, null);
                stmt.setString(7, null);
            }
            
            stmt.setString(8, staff.getId());
            
            int result = stmt.executeUpdate();
            // No conn.commit() needed when autocommit is true
            return result > 0;
        }
    }

    // Update deactivateStaff method:
    public boolean deactivateStaff(String staffId) throws SQLException {
        String query = "UPDATE staff SET is_active = FALSE WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staffId);
            int result = stmt.executeUpdate();
            // No conn.commit() needed when autocommit is true
            return result > 0;
        }
    }

    // Update updateStaffPassword method:
    public boolean updateStaffPassword(String staffId, String newPassword) throws SQLException {
        String query = "UPDATE staff SET password = ? WHERE id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, newPassword);
            stmt.setString(2, staffId);
            
            int result = stmt.executeUpdate();
            // No conn.commit() needed when autocommit is true
            return result > 0;
        }
    }
  
    
    private Staff mapResultSetToStaff(ResultSet rs) throws SQLException {
        String role = rs.getString("role");
        String id = rs.getString("id");
        String name = rs.getString("name");
        int age = rs.getInt("age");
        String gender = rs.getString("gender");
        String username = rs.getString("username");
        String password = rs.getString("password");
        
        switch (role) {
            case "DOCTOR":
                return new Doctor(id, name, age, gender, username, password,
                    rs.getString("specialization"), rs.getString("license_number"));
            
            case "NURSE":
                return new Nurse(id, name, age, gender, username, password,
                    rs.getString("department"));
            
            case "MANAGER":
                return new Manager(id, name, age, gender, username, password,
                    rs.getString("department"));
            
            default:
                throw new SQLException("Unknown staff role: " + role);
        }
    }
    
}