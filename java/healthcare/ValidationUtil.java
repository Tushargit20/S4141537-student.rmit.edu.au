package com.rmit.healthcare.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * ValidationUtil - Utility class for input validation
 * Provides static methods for validating various types of input
 * 
 * Design Decisions:
 * - Static utility class (no instantiation needed)
 * - Comprehensive validation for all user inputs
 * - Regular expressions for pattern matching
 * - Clear error messages for validation failures
 * - Follows Single Responsibility Principle - only handles validation
 * 
 * @author RMIT Healthcare System
 */
public class ValidationUtil {
    
    // Regular expression patterns for validation
    private static final Pattern EMAIL_PATTERN = 
        Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    
    private static final Pattern PHONE_PATTERN = 
        Pattern.compile("^(\\+61|0)[2-9]\\d{8}$");
    
    private static final Pattern MEDICARE_PATTERN = 
        Pattern.compile("^\\d{10}$");
    
    private static final Pattern NAME_PATTERN = 
        Pattern.compile("^[A-Za-z\\s'-]{2,50}$");
    
    private static final Pattern USERNAME_PATTERN = 
        Pattern.compile("^[A-Za-z0-9_]{3,20}$");
    
    private static final Pattern PASSWORD_PATTERN = 
        Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&])[A-Za-z\\d@$!%*?&]{8,}$");
    
    // Date formatters
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    
    // Private constructor to prevent instantiation
    private ValidationUtil() {
        throw new AssertionError("ValidationUtil is a utility class and cannot be instantiated");
    }
    
    /**
     * Validate email address
     * 
     * @param email Email to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email.trim()).matches();
    }
    
    /**
     * Validate Australian phone number
     * 
     * @param phone Phone number to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidPhone(String phone) {
        if (phone == null || phone.trim().isEmpty()) {
            return false;
        }
        // Remove spaces and hyphens for validation
        String cleanPhone = phone.replaceAll("[\\s-]", "");
        return PHONE_PATTERN.matcher(cleanPhone).matches();
    }
    
    /**
     * Validate Medicare number
     * 
     * @param medicare Medicare number to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidMedicare(String medicare) {
        if (medicare == null || medicare.trim().isEmpty()) {
            return false;
        }
        // Remove spaces for validation
        String cleanMedicare = medicare.replaceAll("\\s", "");
        return MEDICARE_PATTERN.matcher(cleanMedicare).matches();
    }
    
    /**
     * Validate person name (first or last)
     * 
     * @param name Name to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return false;
        }
        return NAME_PATTERN.matcher(name.trim()).matches();
    }
    
    /**
     * Validate username
     * 
     * @param username Username to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidUsername(String username) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        return USERNAME_PATTERN.matcher(username.trim()).matches();
    }
    
    /**
     * Validate password strength
     * Must contain: uppercase, lowercase, digit, special character, minimum 8 characters
     * 
     * @param password Password to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidPassword(String password) {
        if (password == null || password.isEmpty()) {
            return false;
        }
        return PASSWORD_PATTERN.matcher(password).matches();
    }
    
    /**
     * Validate date string
     * 
     * @param dateStr Date string in format dd/MM/yyyy
     * @return true if valid, false otherwise
     */
    public static boolean isValidDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return false;
        }
        try {
            LocalDate.parse(dateStr.trim(), DATE_FORMATTER);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
    
    /**
     * Validate time string
     * 
     * @param timeStr Time string in format HH:mm
     * @return true if valid, false otherwise
     */
    public static boolean isValidTime(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) {
            return false;
        }
        try {
            LocalTime.parse(timeStr.trim(), TIME_FORMATTER);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
    
    /**
     * Validate age (must be between 0 and 150)
     * 
     * @param age Age to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidAge(int age) {
        return age >= 0 && age <= 150;
    }
    
    /**
     * Validate date of birth (cannot be future date)
     * 
     * @param dob Date of birth
     * @return true if valid, false otherwise
     */
    public static boolean isValidDateOfBirth(LocalDate dob) {
        if (dob == null) {
            return false;
        }
        return !dob.isAfter(LocalDate.now());
    }
    
    /**
     * Validate shift time (must be within working hours 00:00 - 23:59)
     * 
     * @param startTime Shift start time
     * @param endTime Shift end time
     * @return true if valid, false otherwise
     */
    public static boolean isValidShiftTime(LocalTime startTime, LocalTime endTime) {
        if (startTime == null || endTime == null) {
            return false;
        }
        
        // End time must be after start time
        if (!endTime.isAfter(startTime)) {
            return false;
        }
        
        // Shift duration must not exceed 12 hours
        long hours = java.time.Duration.between(startTime, endTime).toHours();
        return hours <= 12;
    }
    
    /**
     * Validate medication dosage (positive number)
     * 
     * @param dosage Dosage amount
     * @return true if valid, false otherwise
     */
    public static boolean isValidDosage(double dosage) {
        return dosage > 0 && dosage <= 10000; // Maximum reasonable dosage
    }
    
    /**
     * Validate room number (format: W1R1, W2R6, etc.)
     * 
     * @param roomNumber Room number to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidRoomNumber(String roomNumber) {
        if (roomNumber == null || roomNumber.trim().isEmpty()) {
            return false;
        }
        // Pattern: W[1-2]R[1-6]
        return roomNumber.matches("^W[12]R[1-6]$");
    }
    
    /**
     * Validate bed number (1-4)
     * 
     * @param bedNumber Bed number to validate
     * @return true if valid, false otherwise
     */
    public static boolean isValidBedNumber(int bedNumber) {
        return bedNumber >= 1 && bedNumber <= 4;
    }
    
    /**
     * Check if string is empty or null
     * 
     * @param str String to check
     * @return true if empty or null, false otherwise
     */
    public static boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }
    
    /**
     * Check if string is not empty
     * 
     * @param str String to check
     * @return true if not empty, false otherwise
     */
    public static boolean isNotEmpty(String str) {
        return !isEmpty(str);
    }
    
    /**
     * Sanitize input string (remove potentially harmful characters)
     * 
     * @param input Input string
     * @return Sanitized string
     */
    public static String sanitizeInput(String input) {
        if (input == null) {
            return "";
        }
        // Remove potential SQL injection and XSS characters
        return input.replaceAll("[<>\"';]", "").trim();
    }
    
    /**
     * Format phone number for display
     * 
     * @param phone Phone number
     * @return Formatted phone number
     */
    public static String formatPhone(String phone) {
        if (phone == null || phone.isEmpty()) {
            return "";
        }
        
        String clean = phone.replaceAll("[^\\d+]", "");
        
        if (clean.startsWith("+61")) {
            // Format: +61 4XX XXX XXX
            if (clean.length() == 12) {
                return clean.substring(0, 3) + " " + clean.substring(3, 6) + 
                       " " + clean.substring(6, 9) + " " + clean.substring(9);
            }
        } else if (clean.startsWith("0")) {
            // Format: 04XX XXX XXX
            if (clean.length() == 10) {
                return clean.substring(0, 4) + " " + clean.substring(4, 7) + 
                       " " + clean.substring(7);
            }
        }
        
        return phone;
    }
    
    /**
     * Get password strength message
     * 
     * @param password Password to check
     * @return Strength message
     */
    public static String getPasswordStrengthMessage(String password) {
        if (password == null || password.isEmpty()) {
            return "Password cannot be empty";
        }
        
        if (password.length() < 8) {
            return "Password must be at least 8 characters long";
        }
        
        if (!password.matches(".*[A-Z].*")) {
            return "Password must contain at least one uppercase letter";
        }
        
        if (!password.matches(".*[a-z].*")) {
            return "Password must contain at least one lowercase letter";
        }
        
        if (!password.matches(".*\\d.*")) {
            return "Password must contain at least one digit";
        }
        
        if (!password.matches(".*[@$!%*?&].*")) {
            return "Password must contain at least one special character (@$!%*?&)";
        }
        
        return "Password is strong";
    }
    
    /**
     * Parse date string to LocalDate
     * 
     * @param dateStr Date string in format dd/MM/yyyy
     * @return LocalDate or null if invalid
     */
    public static LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(dateStr.trim(), DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
    
    /**
     * Parse time string to LocalTime
     * 
     * @param timeStr Time string in format HH:mm
     * @return LocalTime or null if invalid
     */
    public static LocalTime parseTime(String timeStr) {
        if (timeStr == null || timeStr.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalTime.parse(timeStr.trim(), TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
    
    /**
     * Format LocalDate to string
     * 
     * @param date Date to format
     * @return Formatted date string
     */
    public static String formatDate(LocalDate date) {
        if (date == null) {
            return "";
        }
        return date.format(DATE_FORMATTER);
    }
    
    /**
     * Format LocalTime to string
     * 
     * @param time Time to format
     * @return Formatted time string
     */
    public static String formatTime(LocalTime time) {
        if (time == null) {
            return "";
        }
        return time.format(TIME_FORMATTER);
    }
}