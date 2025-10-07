package com.rmit.healthcare.util;

import com.rmit.healthcare.dao.*;
import com.rmit.healthcare.model.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.util.List;
import java.util.ArrayList;

/**
 * Report data fetcher - uses only confirmed existing columns
 */
public class ReportDataFetcher {
    
    private static DatabaseConnection dbConnection = DatabaseConnection.getInstance();
    private static PatientDAO patientDAO = new PatientDAO();
    private static StaffDAO staffDAO = new StaffDAO();
    private static ShiftDAO shiftDAO = new ShiftDAO();
    
    /**
     * Get real-time bed occupancy data
     */
    public static BedOccupancyData getBedOccupancyData() throws SQLException {
        Connection conn = dbConnection.getConnection();
        BedOccupancyData data = new BedOccupancyData();
        
        // Query total beds
        String totalQuery = "SELECT COUNT(*) as total FROM beds";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(totalQuery)) {
            if (rs.next()) {
                data.totalBeds = rs.getInt("total");
            }
        }
        
        // Query occupied beds - beds table has is_occupied column
        String occupiedQuery = "SELECT COUNT(*) as occupied FROM beds WHERE is_occupied = TRUE";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(occupiedQuery)) {
            if (rs.next()) {
                data.occupiedBeds = rs.getInt("occupied");
            }
        }
        
        data.availableBeds = data.totalBeds - data.occupiedBeds;
        data.occupancyRate = data.totalBeds > 0 ? 
            (data.occupiedBeds * 100.0 / data.totalBeds) : 0;
        
        // Ward breakdown using ward_id (exists in beds table)
        String wardQuery = """
            SELECT 
                ward_id,
                COUNT(*) as total_beds,
                SUM(CASE WHEN is_occupied = TRUE THEN 1 ELSE 0 END) as occupied_beds
            FROM beds
            WHERE ward_id IS NOT NULL
            GROUP BY ward_id
            ORDER BY ward_id
        """;
        
        data.wardBreakdown = new ArrayList<>();
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(wardQuery)) {
            int wardNum = 1;
            while (rs.next()) {
                WardData ward = new WardData();
                ward.wardId = rs.getString("ward_id");
                ward.wardNumber = wardNum++;
                ward.totalBeds = rs.getInt("total_beds");
                ward.occupiedBeds = rs.getInt("occupied_beds");
                ward.availableBeds = ward.totalBeds - ward.occupiedBeds;
                ward.occupancyRate = ward.totalBeds > 0 ? 
                    (ward.occupiedBeds * 100.0 / ward.totalBeds) : 0;
                data.wardBreakdown.add(ward);
            }
        } catch (SQLException e) {
            System.out.println("Ward breakdown error: " + e.getMessage());
        }
        
        return data;
    }
    
    /**
     * Get real-time patient history data
     */
    public static PatientHistoryData getPatientHistoryData(LocalDate fromDate, LocalDate toDate) throws SQLException {
        PatientHistoryData data = new PatientHistoryData();
        Connection conn = dbConnection.getConnection();
        
        // Total admissions
        String totalQuery = "SELECT COUNT(*) as total FROM patients WHERE admission_date BETWEEN ? AND ?";
        try (PreparedStatement stmt = conn.prepareStatement(totalQuery)) {
            stmt.setDate(1, Date.valueOf(fromDate));
            stmt.setDate(2, Date.valueOf(toDate));
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                data.totalAdmissions = rs.getInt("total");
            }
        } catch (SQLException e) {
            data.totalAdmissions = 0;
        }
        
        // Active patients - using is_discharged column
        String activeQuery = "SELECT COUNT(*) as active FROM patients WHERE is_discharged = FALSE OR is_discharged IS NULL";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(activeQuery)) {
            if (rs.next()) {
                data.activePatients = rs.getInt("active");
            }
        } catch (SQLException e) {
            data.activePatients = 0;
        }
        
        // Discharged patients
        String dischargedQuery = "SELECT COUNT(*) as discharged FROM patients WHERE is_discharged = TRUE";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(dischargedQuery)) {
            if (rs.next()) {
                data.dischargedPatients = rs.getInt("discharged");
            }
        } catch (SQLException e) {
            data.dischargedPatients = 0;
        }
        
        // Emergency cases - check medical_condition column
        String emergencyQuery = "SELECT COUNT(*) as emergency FROM patients WHERE " +
                              "(LOWER(medical_condition) LIKE '%emergency%' OR " +
                              "LOWER(medical_condition) LIKE '%urgent%' OR " +
                              "LOWER(medical_condition) LIKE '%critical%') " +
                              "AND admission_date BETWEEN ? AND ?";
        try (PreparedStatement stmt = conn.prepareStatement(emergencyQuery)) {
            stmt.setDate(1, Date.valueOf(fromDate));
            stmt.setDate(2, Date.valueOf(toDate));
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                data.emergencyCases = rs.getInt("emergency");
            }
        } catch (SQLException e) {
            // Try medical_conditions (plural)
            try {
                emergencyQuery = "SELECT COUNT(*) as emergency FROM patients WHERE " +
                               "(LOWER(medical_conditions) LIKE '%emergency%' OR " +
                               "LOWER(medical_conditions) LIKE '%urgent%') " +
                               "AND admission_date BETWEEN ? AND ?";
                try (PreparedStatement stmt2 = conn.prepareStatement(emergencyQuery)) {
                    stmt2.setDate(1, Date.valueOf(fromDate));
                    stmt2.setDate(2, Date.valueOf(toDate));
                    ResultSet rs = stmt2.executeQuery();
                    if (rs.next()) {
                        data.emergencyCases = rs.getInt("emergency");
                    }
                }
            } catch (SQLException e2) {
                data.emergencyCases = 0;
            }
        }
        
        // Average length of stay
        try {
            String avgStayQuery = """
                SELECT AVG(
                    CASE 
                        WHEN discharge_date IS NOT NULL THEN DATEDIFF(discharge_date, admission_date)
                        ELSE DATEDIFF(CURRENT_DATE, admission_date)
                    END
                ) as avg_stay
                FROM patients
                WHERE admission_date IS NOT NULL AND admission_date BETWEEN ? AND ?
            """;
            
            try (PreparedStatement stmt = conn.prepareStatement(avgStayQuery)) {
                stmt.setDate(1, Date.valueOf(fromDate));
                stmt.setDate(2, Date.valueOf(toDate));
                ResultSet rs = stmt.executeQuery();
                if (rs.next()) {
                    data.averageLengthOfStay = rs.getDouble("avg_stay");
                    if (Double.isNaN(data.averageLengthOfStay)) {
                        data.averageLengthOfStay = 0.0;
                    }
                }
            }
        } catch (SQLException e) {
            data.averageLengthOfStay = 0.0;
        }
        
        // Get patient list - use first_name and last_name which exist
        String patientListQuery = """
            SELECT 
                patient_id,
                first_name,
                last_name,
                age,
                gender,
                COALESCE(medical_condition, medical_conditions, '') as condition,
                admission_date,
                discharge_date,
                status,
                is_discharged
            FROM patients
            WHERE admission_date BETWEEN ? AND ?
            ORDER BY admission_date DESC
            LIMIT 50
        """;
        
        data.recentPatients = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement(patientListQuery)) {
            stmt.setDate(1, Date.valueOf(fromDate));
            stmt.setDate(2, Date.valueOf(toDate));
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                PatientRecord record = new PatientRecord();
                record.patientId = rs.getString("patient_id");
                
                // Build name from first_name and last_name
                String firstName = rs.getString("first_name");
                String lastName = rs.getString("last_name");
                if (firstName != null && lastName != null) {
                    record.name = firstName + " " + lastName;
                } else if (firstName != null) {
                    record.name = firstName;
                } else if (lastName != null) {
                    record.name = lastName;
                } else {
                    record.name = "Unknown";
                }
                
                record.age = rs.getInt("age");
                record.gender = rs.getString("gender");
                record.condition = rs.getString("condition");
                if (record.condition == null || record.condition.isEmpty()) {
                    record.condition = "General";
                }
                
                Timestamp admissionTimestamp = rs.getTimestamp("admission_date");
                if (admissionTimestamp != null) {
                    record.admissionDate = admissionTimestamp.toLocalDateTime();
                }
                
                // Determine status
                boolean isDischarged = rs.getBoolean("is_discharged");
                String status = rs.getString("status");
                
                if (status != null && !status.isEmpty()) {
                    record.status = status;
                } else if (isDischarged) {
                    record.status = "DISCHARGED";
                } else {
                    record.status = "ACTIVE";
                }
                
                data.recentPatients.add(record);
            }
        } catch (SQLException e) {
            System.out.println("Error getting patient list: " + e.getMessage());
            // Don't throw, just return empty list
        }
        
        return data;
    }
    
    /**
     * Get real-time staff compliance data
     */
    public static StaffComplianceData getStaffComplianceData() throws SQLException {
        StaffComplianceData data = new StaffComplianceData();
        
        try {
            List<Staff> allStaff = staffDAO.getAllStaff();
            data.violations = new ArrayList<>();
            data.totalStaff = allStaff.size();
            data.compliantStaff = 0;
            
            // Check daily hour compliance
            for (Staff staff : allStaff) {
                boolean hasViolation = false;
                for (DayOfWeek day : DayOfWeek.values()) {
                    try {
                        double hours = shiftDAO.getDayHours(staff.getId(), day);
                        if (hours > 8) {
                            data.violations.add(String.format("%s on %s: %.1f hours",
                                staff.getName(), day, hours));
                            hasViolation = true;
                        }
                    } catch (Exception e) {
                        // Skip if no shift data
                    }
                }
                if (!hasViolation) {
                    data.compliantStaff++;
                }
            }
            
            data.isFullyCompliant = data.violations.isEmpty();
            
            // Shift coverage analysis
            data.shiftCoverage = new ArrayList<>();
            for (DayOfWeek day : DayOfWeek.values()) {
                ShiftCoverageData coverage = new ShiftCoverageData();
                coverage.day = day;
                
                try {
                    List<Shift> dayShifts = shiftDAO.getShiftsByDay(day);
                    coverage.morningNurses = (int) dayShifts.stream()
                        .filter(s -> s.getShiftType().equals("MORNING"))
                        .count();
                    coverage.afternoonNurses = (int) dayShifts.stream()
                        .filter(s -> s.getShiftType().equals("AFTERNOON"))
                        .count();
                    coverage.doctorHours = (int) dayShifts.stream()
                        .filter(s -> s.getShiftType().equals("DOCTOR"))
                        .count();
                } catch (Exception e) {
                    // Default to 0 if no data
                }
                
                coverage.isCovered = coverage.morningNurses >= 2 && 
                                    coverage.afternoonNurses >= 2 && 
                                    coverage.doctorHours >= 1;
                
                data.shiftCoverage.add(coverage);
            }
            
            // Weekly hours calculation
            data.weeklyHours = new ArrayList<>();
            for (Staff staff : allStaff) {
                if (staff.isActive()) {
                    try {
                        StaffWeeklyHours hours = new StaffWeeklyHours();
                        hours.staffName = staff.getName();
                        hours.role = staff.getRole();
                        hours.weeklyHours = shiftDAO.getWeeklyHours(staff.getId());
                        hours.status = hours.weeklyHours > 56 ? "Over Limit" :
                                      hours.weeklyHours > 40 ? "High" : "Normal";
                        data.weeklyHours.add(hours);
                    } catch (Exception e) {
                        // Skip if can't calculate
                    }
                }
            }
        } catch (Exception e) {
            System.out.println("Staff compliance error: " + e.getMessage());
        }
        
        return data;
    }
    
    /**
     * Generate recommendations based on current system state
     */
    public static List<String> generateRecommendations() throws SQLException {
        List<String> recommendations = new ArrayList<>();
        
        try {
            BedOccupancyData bedData = getBedOccupancyData();
            
            if (bedData.totalBeds == 0) {
                recommendations.add("⚠️ No beds configured in system");
            } else if (bedData.occupancyRate > 90) {
                recommendations.add("⚠️ Critical: Bed occupancy at " + 
                    String.format("%.1f%%", bedData.occupancyRate));
            } else if (bedData.occupancyRate > 80) {
                recommendations.add("⚠️ High bed occupancy: " + 
                    String.format("%.1f%%", bedData.occupancyRate));
            } else {
                recommendations.add("✅ Bed occupancy normal: " + 
                    String.format("%.1f%%", bedData.occupancyRate));
            }
            
            StaffComplianceData staffData = getStaffComplianceData();
            if (!staffData.violations.isEmpty()) {
                recommendations.add("⚠️ " + staffData.violations.size() + 
                    " staff scheduling violations found");
            } else if (staffData.totalStaff > 0) {
                recommendations.add("✅ All staff within hour limits");
            }
            
            // Check shift coverage
            int uncoveredDays = 0;
            for (ShiftCoverageData coverage : staffData.shiftCoverage) {
                if (!coverage.isCovered) {
                    uncoveredDays++;
                }
            }
            if (uncoveredDays > 0) {
                recommendations.add("⚠️ " + uncoveredDays + " days have insufficient coverage");
            }
            
        } catch (Exception e) {
            recommendations.add("⚠️ Unable to generate full recommendations");
        }
        
        if (recommendations.isEmpty()) {
            recommendations.add("✅ System operating normally");
        }
        
        return recommendations;
    }
    
    // Data classes
    public static class BedOccupancyData {
        public int totalBeds = 0;
        public int occupiedBeds = 0;
        public int availableBeds = 0;
        public double occupancyRate = 0.0;
        public List<WardData> wardBreakdown = new ArrayList<>();
    }
    
    public static class WardData {
        public int wardNumber;
        public String wardId;
        public int totalBeds;
        public int occupiedBeds;
        public int availableBeds;
        public double occupancyRate;
    }
    
    public static class StaffComplianceData {
        public boolean isFullyCompliant = true;
        public List<String> violations = new ArrayList<>();
        public int totalStaff = 0;
        public int compliantStaff = 0;
        public List<ShiftCoverageData> shiftCoverage = new ArrayList<>();
        public List<StaffWeeklyHours> weeklyHours = new ArrayList<>();
    }
    
    public static class ShiftCoverageData {
        public DayOfWeek day;
        public int morningNurses = 0;
        public int afternoonNurses = 0;
        public int doctorHours = 0;
        public boolean isCovered = false;
    }
    
    public static class StaffWeeklyHours {
        public String staffName;
        public String role;
        public double weeklyHours = 0.0;
        public String status = "Normal";
    }
    
    public static class PatientHistoryData {
        public int totalAdmissions = 0;
        public int activePatients = 0;
        public int dischargedPatients = 0;
        public int emergencyCases = 0;
        public double averageLengthOfStay = 0.0;
        public List<PatientRecord> recentPatients = new ArrayList<>();
    }
    
    public static class PatientRecord {
        public String patientId;
        public String name = "Unknown";
        public int age;
        public String gender;
        public String condition = "General";
        public java.time.LocalDateTime admissionDate;
        public String doctorName = "N/A";
        public String nurseName = "N/A";
        public String status = "ACTIVE";
    }
}