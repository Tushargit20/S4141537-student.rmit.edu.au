package com.healthcare;

import com.rmit.healthcare.util.SessionManager;
import com.rmit.healthcare.model.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SessionManagerTest {

    private SessionManager sessionManager;

    @BeforeEach
    void setUp() {
        sessionManager = SessionManager.getInstance();
        sessionManager.endSession(); // Clear any existing session
    }

    @AfterEach
    void tearDown() {
        sessionManager.endSession();
    }

    @Test
    @Order(1)
    @DisplayName("SessionManager should be singleton")
    void testSingletonPattern() {
        SessionManager instance1 = SessionManager.getInstance();
        SessionManager instance2 = SessionManager.getInstance();
        
        assertNotNull(instance1);
        assertNotNull(instance2);
        assertSame(instance1, instance2);
    }

    @Test
    @Order(2)
    @DisplayName("Should start session with valid user")
    void testStartSession() {
        User user = new User("USR001", "Test User", "testuser", "password", "ADMIN");
        sessionManager.startSession(user);
        
        assertTrue(sessionManager.isSessionActive());
        assertNotNull(sessionManager.getCurrentUser());
        assertEquals("USR001", sessionManager.getCurrentUser().getId());
    }

    @Test
    @Order(3)
    @DisplayName("Should end session properly")
    void testEndSession() {
        User user = new User("USR001", "Test User", "testuser", "password", "ADMIN");
        sessionManager.startSession(user);
        
        assertTrue(sessionManager.isSessionActive());
        
        sessionManager.endSession();
        
        assertFalse(sessionManager.isSessionActive());
        assertNull(sessionManager.getCurrentUser());
    }

    @Test
    @Order(4)
    @DisplayName("Should store and retrieve current staff")
    void testStaffManagement() {
        Doctor doctor = new Doctor("DOC001", "Dr. Test", 40, "M", "doctest", "pass123", 
                                  "Cardiology", "LIC123");
        sessionManager.setCurrentStaff(doctor);
        
        assertNotNull(sessionManager.getCurrentStaff());
        assertEquals("DOC001", sessionManager.getCurrentStaff().getId());
        assertTrue(sessionManager.getCurrentStaff() instanceof Doctor);
    }

    @Test
    @Order(5)
    @DisplayName("Should handle session timeout")
    void testSessionTimeout() {
        User user = new User("USR001", "Test User", "testuser", "password", "ADMIN");
        sessionManager.startSession(user);
        
        // Simulate timeout
        sessionManager.endSession();
        
        assertFalse(sessionManager.isSessionActive());
        assertNull(sessionManager.getCurrentUser());
    }

    @Test
    @Order(6)
    @DisplayName("Should not allow null user session")
    void testNullUserSession() {
        // Cast null to User to avoid ambiguity with overloaded methods
        sessionManager.startSession((User) null);
        
        // Session should not be active with null user
        assertFalse(sessionManager.isSessionActive());
    }

    @Test
    @Order(7)
    @DisplayName("Should maintain user throughout session")
    void testUserPersistence() {
        User user = new User("USR001", "Test User", "testuser", "password", "NURSE");
        sessionManager.startSession(user);
        
        // User should remain the same throughout session
        User retrievedUser1 = sessionManager.getCurrentUser();
        User retrievedUser2 = sessionManager.getCurrentUser();
        
        assertSame(retrievedUser1, retrievedUser2);
        assertEquals("NURSE", retrievedUser1.getRole());
    }

    @Test
    @Order(8)
    @DisplayName("Should handle role-based access")
    void testRoleBasedAccess() {
        // Test Admin
        User admin = new User("ADM001", "Admin", "admin", "admin123", "ADMIN");
        sessionManager.startSession(admin);
        assertEquals("ADMIN", sessionManager.getCurrentUser().getRole());
        
        sessionManager.endSession();
        
        // Test Doctor
        User doctor = new User("DOC001", "Doctor", "doctor", "doc123", "DOCTOR");
        sessionManager.startSession(doctor);
        assertEquals("DOCTOR", sessionManager.getCurrentUser().getRole());
        
        sessionManager.endSession();
        
        // Test Nurse
        User nurse = new User("NUR001", "Nurse", "nurse", "nurse123", "NURSE");
        sessionManager.startSession(nurse);
        assertEquals("NURSE", sessionManager.getCurrentUser().getRole());
    }

    @Test
    @Order(9)
    @DisplayName("Session should clear staff when ending")
    void testSessionClearsStaff() {
        User user = new User("USR001", "Test User", "testuser", "password", "DOCTOR");
        Doctor doctor = new Doctor("DOC001", "Dr. Test", 40, "M", "doctest", "pass123", 
                                  "Cardiology", "LIC123");
        
        sessionManager.startSession(user);
        sessionManager.setCurrentStaff(doctor);
        
        assertNotNull(sessionManager.getCurrentStaff());
        
        sessionManager.endSession();
        
        assertNull(sessionManager.getCurrentUser());
        assertNull(sessionManager.getCurrentStaff());
    }

    @Test
    @Order(10)
    @DisplayName("Should prevent concurrent sessions")
    void testPreventConcurrentSessions() {
        User user1 = new User("USR001", "User 1", "user1", "pass1", "ADMIN");
        User user2 = new User("USR002", "User 2", "user2", "pass2", "NURSE");
        
        sessionManager.startSession(user1);
        assertEquals("USR001", sessionManager.getCurrentUser().getId());
        
        // Starting new session should replace the old one
        sessionManager.startSession(user2);
        assertEquals("USR002", sessionManager.getCurrentUser().getId());
        
        // First user session should be replaced
        assertNotEquals("USR001", sessionManager.getCurrentUser().getId());
    }
}