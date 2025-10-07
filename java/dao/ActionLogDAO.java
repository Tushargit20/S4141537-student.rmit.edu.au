// ============= ActionLogDAO.java =============
package com.rmit.healthcare.dao;

import com.rmit.healthcare.model.ActionLog;
import java.sql.*;
import java.util.*;
import java.util.Date;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Data Access Object for Action Log operations.
 * Design Decision: Comprehensive audit logging for compliance and security.
 * Provides detailed activity tracking and reporting capabilities.
 */
public class ActionLogDAO {
    private static final Logger LOGGER = Logger.getLogger(ActionLogDAO.class.getName());
    private DatabaseConnection dbConnection;
    
    public ActionLogDAO() {
        this.dbConnection = DatabaseConnection.getInstance();
    }
    
    /**
     * Add a new action log entry
     */
    public boolean addLog(ActionLog log) throws SQLException {
        String query = """
            INSERT INTO action_logs (log_id, timestamp, staff_id, action, 
                                   entity_type, entity_id, details, ip_address)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?)
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, log.getLogId());
            stmt.setTimestamp(2, new Timestamp(log.getTimestamp().getTime()));
            stmt.setString(3, log.getStaffId());
            stmt.setString(4, log.getAction());
            stmt.setString(5, log.getEntityType());
            stmt.setString(6, log.getEntityId());
            stmt.setString(7, log.getDetails());
            stmt.setString(8, log.getIpAddress());
            
            int result = stmt.executeUpdate();
            conn.commit();
            
            if (result > 0) {
                LOGGER.fine("Action logged: " + log.getAction() + " by " + log.getStaffId());
                return true;
            }
            
            return false;
        }
    }
    
    /**
     * Get action log by ID
     */
    public ActionLog getLogById(String logId) throws SQLException {
        String query = "SELECT * FROM action_logs WHERE log_id = ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, logId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToActionLog(rs);
            }
            
            return null;
        }
    }
    
    /**
     * Get all logs for a specific staff member
     */
    public List<ActionLog> getLogsByStaffId(String staffId) throws SQLException {
        List<ActionLog> logs = new ArrayList<>();
        String query = """
            SELECT * FROM action_logs 
            WHERE staff_id = ? 
            ORDER BY timestamp DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staffId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                logs.add(mapResultSetToActionLog(rs));
            }
            
            LOGGER.info("Retrieved " + logs.size() + " logs for staff: " + staffId);
            return logs;
        }
    }
    
    /**
     * Get logs by action type
     */
    public List<ActionLog> getLogsByAction(String action) throws SQLException {
        List<ActionLog> logs = new ArrayList<>();
        String query = """
            SELECT * FROM action_logs 
            WHERE action = ? 
            ORDER BY timestamp DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, action);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                logs.add(mapResultSetToActionLog(rs));
            }
            
            return logs;
        }
    }
    
    /**
     * Get logs for a specific entity
     */
    public List<ActionLog> getLogsByEntity(String entityType, String entityId) throws SQLException {
        List<ActionLog> logs = new ArrayList<>();
        String query = """
            SELECT * FROM action_logs 
            WHERE entity_type = ? AND entity_id = ? 
            ORDER BY timestamp DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, entityType);
            stmt.setString(2, entityId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                logs.add(mapResultSetToActionLog(rs));
            }
            
            return logs;
        }
    }
    
    /**
     * Get logs within a date range
     */
    public List<ActionLog> getLogsByDateRange(Date startDate, Date endDate) throws SQLException {
        List<ActionLog> logs = new ArrayList<>();
        String query = """
            SELECT * FROM action_logs 
            WHERE timestamp BETWEEN ? AND ? 
            ORDER BY timestamp DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setTimestamp(1, new Timestamp(startDate.getTime()));
            stmt.setTimestamp(2, new Timestamp(endDate.getTime()));
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                logs.add(mapResultSetToActionLog(rs));
            }
            
            LOGGER.info("Retrieved " + logs.size() + " logs between " + startDate + " and " + endDate);
            return logs;
        }
    }
    
    /**
     * Get recent logs (last N logs)
     */
    public List<ActionLog> getRecentLogs(int limit) throws SQLException {
        List<ActionLog> logs = new ArrayList<>();
        String query = """
            SELECT * FROM action_logs 
            ORDER BY timestamp DESC 
            LIMIT ?
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setInt(1, limit);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                logs.add(mapResultSetToActionLog(rs));
            }
            
            return logs;
        }
    }
    
    /**
     * Search logs by keyword in details
     */
    public List<ActionLog> searchLogs(String keyword) throws SQLException {
        List<ActionLog> logs = new ArrayList<>();
        String query = """
            SELECT * FROM action_logs 
            WHERE details LIKE ? 
            OR action LIKE ? 
            OR entity_type LIKE ?
            ORDER BY timestamp DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            String searchPattern = "%" + keyword + "%";
            stmt.setString(1, searchPattern);
            stmt.setString(2, searchPattern);
            stmt.setString(3, searchPattern);
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                logs.add(mapResultSetToActionLog(rs));
            }
            
            return logs;
        }
    }
    
    /**
     * Get failed login attempts
     */
    public List<ActionLog> getFailedLoginAttempts(Date since) throws SQLException {
        List<ActionLog> logs = new ArrayList<>();
        String query = """
            SELECT * FROM action_logs 
            WHERE action = 'LOGIN_FAILED' 
            AND timestamp >= ? 
            ORDER BY timestamp DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setTimestamp(1, new Timestamp(since.getTime()));
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                logs.add(mapResultSetToActionLog(rs));
            }
            
            return logs;
        }
    }
    
    /**
     * Get unauthorized access attempts
     */
    public List<ActionLog> getUnauthorizedAccessAttempts() throws SQLException {
        List<ActionLog> logs = new ArrayList<>();
        String query = """
            SELECT * FROM action_logs 
            WHERE action LIKE '%UNAUTHORIZED%' 
            OR action LIKE '%DENIED%'
            ORDER BY timestamp DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                logs.add(mapResultSetToActionLog(rs));
            }
            
            return logs;
        }
    }
    
    /**
     * Get activity statistics for a staff member
     */
    public Map<String, Integer> getStaffActivityStatistics(String staffId, Date startDate, Date endDate) 
            throws SQLException {
        Map<String, Integer> stats = new HashMap<>();
        String query = """
            SELECT action, COUNT(*) as count 
            FROM action_logs 
            WHERE staff_id = ? 
            AND timestamp BETWEEN ? AND ? 
            GROUP BY action
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, staffId);
            stmt.setTimestamp(2, new Timestamp(startDate.getTime()));
            stmt.setTimestamp(3, new Timestamp(endDate.getTime()));
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                stats.put(rs.getString("action"), rs.getInt("count"));
            }
            
            return stats;
        }
    }
    
    /**
     * Get system-wide activity statistics
     */
    public Map<String, Object> getSystemStatistics(Date startDate, Date endDate) throws SQLException {
        Map<String, Object> stats = new HashMap<>();
        
        // Total actions
        String totalQuery = """
            SELECT COUNT(*) as total_actions,
                   COUNT(DISTINCT staff_id) as unique_users,
                   COUNT(DISTINCT DATE(timestamp)) as active_days
            FROM action_logs 
            WHERE timestamp BETWEEN ? AND ?
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(totalQuery)) {
            
            stmt.setTimestamp(1, new Timestamp(startDate.getTime()));
            stmt.setTimestamp(2, new Timestamp(endDate.getTime()));
            
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                stats.put("total_actions", rs.getInt("total_actions"));
                stats.put("unique_users", rs.getInt("unique_users"));
                stats.put("active_days", rs.getInt("active_days"));
            }
        }
        
        // Actions by type
        String actionQuery = """
            SELECT action, COUNT(*) as count 
            FROM action_logs 
            WHERE timestamp BETWEEN ? AND ? 
            GROUP BY action 
            ORDER BY count DESC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(actionQuery)) {
            
            stmt.setTimestamp(1, new Timestamp(startDate.getTime()));
            stmt.setTimestamp(2, new Timestamp(endDate.getTime()));
            
            ResultSet rs = stmt.executeQuery();
            
            Map<String, Integer> actionCounts = new LinkedHashMap<>();
            while (rs.next()) {
                actionCounts.put(rs.getString("action"), rs.getInt("count"));
            }
            stats.put("actions_by_type", actionCounts);
        }
        
        // Most active users
        String userQuery = """
            SELECT s.name, s.role, COUNT(*) as action_count 
            FROM action_logs al
            JOIN staff s ON al.staff_id = s.id
            WHERE al.timestamp BETWEEN ? AND ? 
            GROUP BY al.staff_id, s.name, s.role
            ORDER BY action_count DESC 
            LIMIT 10
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(userQuery)) {
            
            stmt.setTimestamp(1, new Timestamp(startDate.getTime()));
            stmt.setTimestamp(2, new Timestamp(endDate.getTime()));
            
            ResultSet rs = stmt.executeQuery();
            
            List<Map<String, Object>> activeUsers = new ArrayList<>();
            while (rs.next()) {
                Map<String, Object> user = new HashMap<>();
                user.put("name", rs.getString("name"));
                user.put("role", rs.getString("role"));
                user.put("action_count", rs.getInt("action_count"));
                activeUsers.add(user);
            }
            stats.put("most_active_users", activeUsers);
        }
        
        return stats;
    }
    
    /**
     * Delete old logs (for maintenance)
     */
    public int deleteOldLogs(Date beforeDate) throws SQLException {
        String query = "DELETE FROM action_logs WHERE timestamp < ?";
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setTimestamp(1, new Timestamp(beforeDate.getTime()));
            
            int deletedCount = stmt.executeUpdate();
            conn.commit();
            
            LOGGER.info("Deleted " + deletedCount + " old log entries before " + beforeDate);
            return deletedCount;
        }
    }
    
    /**
     * Export logs to CSV format
     */
    public String exportLogsToCSV(Date startDate, Date endDate) throws SQLException {
        StringBuilder csv = new StringBuilder();
        csv.append("Timestamp,Staff ID,Action,Entity Type,Entity ID,Details,IP Address\n");
        
        List<ActionLog> logs = getLogsByDateRange(startDate, endDate);
        
        for (ActionLog log : logs) {
            csv.append(log.getTimestamp()).append(",");
            csv.append(log.getStaffId()).append(",");
            csv.append(log.getAction()).append(",");
            csv.append(log.getEntityType()).append(",");
            csv.append(log.getEntityId()).append(",");
            csv.append("\"").append(log.getDetails()).append("\",");
            csv.append(log.getIpAddress()).append("\n");
        }
        
        return csv.toString();
    }
    
    /**
     * Log login attempt
     */
    public void logLoginAttempt(String username, boolean success, String ipAddress) {
        try {
            String action = success ? "LOGIN_SUCCESS" : "LOGIN_FAILED";
            ActionLog log = new ActionLog(
                UUID.randomUUID().toString(),
                username,
                action,
                "AUTHENTICATION",
                username,
                success ? "Successful login" : "Failed login attempt"
            );
            log.setIpAddress(ipAddress);
            
            addLog(log);
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Failed to log login attempt", e);
        }
    }
    
    /**
     * Log data access
     */
    public void logDataAccess(String staffId, String action, String entityType, 
                              String entityId, String details) {
        try {
            ActionLog log = new ActionLog(
                UUID.randomUUID().toString(),
                staffId,
                action,
                entityType,
                entityId,
                details
            );
            
            // Try to get IP address
            try {
                log.setIpAddress(java.net.InetAddress.getLocalHost().getHostAddress());
            } catch (Exception e) {
                // Ignore IP address errors
            }
            
            addLog(log);
            
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Failed to log data access", e);
        }
    }
    
    /**
     * Map ResultSet to ActionLog
     */
    private ActionLog mapResultSetToActionLog(ResultSet rs) throws SQLException {
        ActionLog log = new ActionLog(
            rs.getString("log_id"),
            rs.getString("staff_id"),
            rs.getString("action"),
            rs.getString("entity_type"),
            rs.getString("entity_id"),
            rs.getString("details")
        );
        
        // Set timestamp
        log.setTimestamp(rs.getTimestamp("timestamp"));
        
        // Set IP address if available
        String ipAddress = rs.getString("ip_address");
        if (ipAddress != null) {
            log.setIpAddress(ipAddress);
        }
        
        return log;
    }
    
    /**
     * Get audit trail for compliance reporting
     */
    public List<Map<String, Object>> getAuditTrail(String entityType, String entityId) 
            throws SQLException {
        List<Map<String, Object>> trail = new ArrayList<>();
        
        String query = """
            SELECT al.*, s.name as staff_name, s.role 
            FROM action_logs al
            LEFT JOIN staff s ON al.staff_id = s.id
            WHERE al.entity_type = ? AND al.entity_id = ?
            ORDER BY al.timestamp ASC
        """;
        
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {
            
            stmt.setString(1, entityType);
            stmt.setString(2, entityId);
            
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                Map<String, Object> entry = new HashMap<>();
                entry.put("timestamp", rs.getTimestamp("timestamp"));
                entry.put("staff_id", rs.getString("staff_id"));
                entry.put("staff_name", rs.getString("staff_name"));
                entry.put("staff_role", rs.getString("role"));
                entry.put("action", rs.getString("action"));
                entry.put("details", rs.getString("details"));
                entry.put("ip_address", rs.getString("ip_address"));
                
                trail.add(entry);
            }
        }
        
        return trail;
    }
}