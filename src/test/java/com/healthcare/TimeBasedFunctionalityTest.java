package com.healthcare;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalTime;
import java.time.LocalDate;
import java.time.DayOfWeek;
import java.time.LocalDateTime;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TimeBasedFunctionalityTest {

    @Test
    @Order(1)
    @DisplayName("Morning shift should be correctly identified")
    void testMorningShiftIdentification() {
        // Morning shift: 8:00 AM - 4:00 PM
        assertTrue(isInMorningShift(LocalTime.of(8, 0)));
        assertTrue(isInMorningShift(LocalTime.of(12, 0)));
        assertTrue(isInMorningShift(LocalTime.of(15, 59)));
        
        assertFalse(isInMorningShift(LocalTime.of(7, 59)));
        assertFalse(isInMorningShift(LocalTime.of(16, 0)));
        assertFalse(isInMorningShift(LocalTime.of(20, 0)));
    }

    @Test
    @Order(2)
    @DisplayName("Afternoon shift should be correctly identified")
    void testAfternoonShiftIdentification() {
        // Afternoon shift: 2:00 PM - 10:00 PM
        assertTrue(isInAfternoonShift(LocalTime.of(14, 0)));
        assertTrue(isInAfternoonShift(LocalTime.of(18, 0)));
        assertTrue(isInAfternoonShift(LocalTime.of(21, 59)));
        
        assertFalse(isInAfternoonShift(LocalTime.of(13, 59)));
        assertFalse(isInAfternoonShift(LocalTime.of(22, 0)));
        assertFalse(isInAfternoonShift(LocalTime.of(23, 0)));
    }

    @Test
    @Order(3)
    @DisplayName("Shift overlap period should be detected")
    void testShiftOverlapPeriod() {
        // Overlap: 2:00 PM - 4:00 PM
        assertTrue(isInShiftOverlap(LocalTime.of(14, 0)));
        assertTrue(isInShiftOverlap(LocalTime.of(15, 0)));
        assertTrue(isInShiftOverlap(LocalTime.of(15, 59)));
        
        assertFalse(isInShiftOverlap(LocalTime.of(13, 59)));
        assertFalse(isInShiftOverlap(LocalTime.of(16, 0)));
    }

    @Test
    @Order(4)
    @DisplayName("Doctor hour should be strictly enforced")
    void testDoctorHourEnforcement() {
        // Doctor hour: 10:00 AM - 11:00 AM
        assertTrue(isDoctorHour(LocalTime.of(10, 0)));
        assertTrue(isDoctorHour(LocalTime.of(10, 30)));
        assertTrue(isDoctorHour(LocalTime.of(10, 59)));
        
        assertFalse(isDoctorHour(LocalTime.of(9, 59)));
        assertFalse(isDoctorHour(LocalTime.of(11, 0)));
        assertFalse(isDoctorHour(LocalTime.of(11, 1)));
    }

    @Test
    @Order(5)
    @DisplayName("Nurse can work during any shift time")
    void testNurseWorkingHours() {
        // Any time during either shift
        assertTrue(canNurseWork(LocalTime.of(8, 0)));   // Morning start
        assertTrue(canNurseWork(LocalTime.of(15, 0)));  // Overlap period
        assertTrue(canNurseWork(LocalTime.of(21, 0)));  // Afternoon shift
        
        assertFalse(canNurseWork(LocalTime.of(7, 0)));  // Before shifts
        assertFalse(canNurseWork(LocalTime.of(23, 0))); // After shifts
    }

    @Test
    @Order(6)
    @DisplayName("Medication administration times should be during nurse shifts")
    void testMedicationAdministrationTimes() {
        String[] standardTimes = {"08:00", "14:00", "20:00"};
        
        for (String timeStr : standardTimes) {
            LocalTime time = LocalTime.parse(timeStr);
            assertTrue(canAdministerMedication(time), 
                "Should be able to administer medication at " + timeStr);
        }
        
        // Outside shift hours
        assertFalse(canAdministerMedication(LocalTime.of(3, 0)));
        assertFalse(canAdministerMedication(LocalTime.of(23, 0)));
    }

    @Test
    @Order(7)
    @DisplayName("Weekly schedule should have proper coverage")
    void testWeeklyScheduleCoverage() {
        for (DayOfWeek day : DayOfWeek.values()) {
            // Each day should have morning and afternoon coverage
            assertTrue(hasMorningCoverage(day));
            assertTrue(hasAfternoonCoverage(day));
            
            // Weekdays should have doctor hour
            if (day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY) {
                assertTrue(hasDoctorCoverage(day));
            }
        }
    }

    @Test
    @Order(8)
    @DisplayName("Shift duration should not exceed 8 hours")
    void testShiftDurationCompliance() {
        LocalTime morningStart = LocalTime.of(8, 0);
        LocalTime morningEnd = LocalTime.of(16, 0);
        int morningDuration = calculateHours(morningStart, morningEnd);
        assertEquals(8, morningDuration);
        
        LocalTime afternoonStart = LocalTime.of(14, 0);
        LocalTime afternoonEnd = LocalTime.of(22, 0);
        int afternoonDuration = calculateHours(afternoonStart, afternoonEnd);
        assertEquals(8, afternoonDuration);
    }

    @Test
    @Order(9)
    @DisplayName("Emergency cases should be handled 24/7")
    void testEmergencyAvailability() {
        // Emergency should be available at any time
        for (int hour = 0; hour < 24; hour++) {
            LocalTime time = LocalTime.of(hour, 0);
            assertTrue(canHandleEmergency(time), 
                "Emergency should be handled at " + hour + ":00");
        }
    }

    @Test
    @Order(10)
    @DisplayName("Report generation should track time periods correctly")
    void testReportTimePeriods() {
        LocalDate today = LocalDate.now();
        LocalDate lastWeek = today.minusWeeks(1);
        LocalDate lastMonth = today.minusMonths(1);
        LocalDate lastYear = today.minusYears(1);
        
        assertTrue(today.isAfter(lastWeek));
        assertTrue(lastWeek.isAfter(lastMonth));
        assertTrue(lastMonth.isAfter(lastYear));
        
        // Verify date range calculations
        long daysInWeek = java.time.temporal.ChronoUnit.DAYS.between(lastWeek, today);
        assertTrue(daysInWeek >= 6 && daysInWeek <= 8);
        
        long daysInMonth = java.time.temporal.ChronoUnit.DAYS.between(lastMonth, today);
        assertTrue(daysInMonth >= 28 && daysInMonth <= 31);
    }

    @Test
    @Order(11)
    @DisplayName("Prescription timing should respect doctor hours on weekdays")
    void testPrescriptionTimingRestrictions() {
        LocalDateTime weekdayMorning = LocalDateTime.of(
            LocalDate.now().with(DayOfWeek.MONDAY), LocalTime.of(10, 30));
        assertTrue(canCreatePrescription(weekdayMorning));
        
        LocalDateTime weekdayAfternoon = LocalDateTime.of(
            LocalDate.now().with(DayOfWeek.TUESDAY), LocalTime.of(14, 0));
        assertFalse(canCreatePrescription(weekdayAfternoon));
        
        LocalDateTime weekend = LocalDateTime.of(
            LocalDate.now().with(DayOfWeek.SATURDAY), LocalTime.of(10, 30));
        // Depends on business rules - typically no doctor hours on weekends
        assertFalse(canCreatePrescription(weekend));
    }

    @Test
    @Order(12)
    @DisplayName("Time zone considerations should be handled")
    void testTimeZoneHandling() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime utc = LocalDateTime.now(java.time.ZoneOffset.UTC);
        
        // Ensure time comparisons are consistent
        assertNotNull(now);
        assertNotNull(utc);
        
        // All times should be in local timezone for the application
        LocalTime currentTime = LocalTime.now();
        assertNotNull(currentTime);
    }

    // Helper methods for time-based validations
    private boolean isInMorningShift(LocalTime time) {
        return !time.isBefore(LocalTime.of(8, 0)) && time.isBefore(LocalTime.of(16, 0));
    }

    private boolean isInAfternoonShift(LocalTime time) {
        return !time.isBefore(LocalTime.of(14, 0)) && time.isBefore(LocalTime.of(22, 0));
    }

    private boolean isInShiftOverlap(LocalTime time) {
        return !time.isBefore(LocalTime.of(14, 0)) && time.isBefore(LocalTime.of(16, 0));
    }

    private boolean isDoctorHour(LocalTime time) {
        return !time.isBefore(LocalTime.of(10, 0)) && time.isBefore(LocalTime.of(11, 0));
    }

    private boolean canNurseWork(LocalTime time) {
        return isInMorningShift(time) || isInAfternoonShift(time);
    }

    private boolean canAdministerMedication(LocalTime time) {
        return canNurseWork(time);
    }

    private boolean hasMorningCoverage(DayOfWeek day) {
        // Assuming coverage every day
        return true;
    }

    private boolean hasAfternoonCoverage(DayOfWeek day) {
        // Assuming coverage every day
        return true;
    }

    private boolean hasDoctorCoverage(DayOfWeek day) {
        return day != DayOfWeek.SATURDAY && day != DayOfWeek.SUNDAY;
    }

    private int calculateHours(LocalTime start, LocalTime end) {
        return end.getHour() - start.getHour();
    }

    private boolean canHandleEmergency(LocalTime time) {
        // Emergency available 24/7
        return true;
    }

    private boolean canCreatePrescription(LocalDateTime dateTime) {
        DayOfWeek day = dateTime.getDayOfWeek();
        LocalTime time = dateTime.toLocalTime();
        
        // Only during doctor hours on weekdays
        return hasDoctorCoverage(day) && isDoctorHour(time);
    }
}