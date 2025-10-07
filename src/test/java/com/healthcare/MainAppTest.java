package com.healthcare;

import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;
import com.rmit.healthcare.model.User;
import com.rmit.healthcare.util.SessionManager;
import com.rmit.healthcare.MainApp;
import com.rmit.healthcare.dao.DatabaseConnection;

import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;
import static org.testfx.api.FxAssert.verifyThat;
import static org.testfx.matcher.control.LabeledMatchers.hasText;

@ExtendWith(ApplicationExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MainAppTest {

    private Stage stage;
    private MainApp mainApp;
    
    @Start
    public void start(Stage stage) throws Exception {
        this.stage = stage;
        this.mainApp = new MainApp();
        mainApp.init();
        mainApp.start(stage);
    }

    @BeforeEach
    void setUp() {
        // Clear any existing session
        SessionManager.getInstance().endSession();
    }

    @AfterEach
    void tearDown() {
        // Clean up after each test
        Platform.runLater(() -> {
            if (stage != null && stage.isShowing()) {
                stage.close();
            }
        });
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    @Order(1)
    @DisplayName("Application should initialize successfully")
    void testApplicationInitialization() {
        assertNotNull(mainApp);
        assertNotNull(MainApp.getAppName());
        assertEquals("RMIT Healthcare Management System", MainApp.getAppName());
        assertNotNull(MainApp.getAppVersion());
    }

    @Test
    @Order(2)
    @DisplayName("Primary stage should be configured correctly")
    void testPrimaryStageConfiguration() {
        Platform.runLater(() -> {
            assertNotNull(MainApp.getPrimaryStage());
            assertTrue(MainApp.getPrimaryStage().getTitle().contains("RMIT Healthcare"));
            assertFalse(MainApp.getPrimaryStage().isResizable());
        });
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    @Order(3)
    @DisplayName("Login screen should be displayed on startup")
    void testLoginScreenDisplay(FxRobot robot) {
        // Verify login screen is shown
        Platform.runLater(() -> {
            Scene scene = MainApp.getPrimaryStage().getScene();
            assertNotNull(scene);
            assertTrue(scene.getWidth() > 0);
            assertTrue(scene.getHeight() > 0);
        });
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    @Order(4)
    @DisplayName("Should authenticate valid admin credentials")
    void testAdminAuthentication(FxRobot robot) throws TimeoutException {
        // Enter admin credentials
        robot.clickOn("#usernameField").write("admin");
        robot.clickOn("#passwordField").write("admin123");
        robot.clickOn("#loginButton");
        
        WaitForAsyncUtils.waitForFxEvents();
        
        // Verify session started
        Platform.runLater(() -> {
            User currentUser = SessionManager.getInstance().getCurrentUser();
            assertNotNull(currentUser);
            assertEquals("ADMIN", currentUser.getRole());
        });
    }

    @Test
    @Order(5)
    @DisplayName("Should reject invalid credentials")
    void testInvalidAuthentication(FxRobot robot) {
        robot.clickOn("#usernameField").write("invalid");
        robot.clickOn("#passwordField").write("wrong");
        robot.clickOn("#loginButton");
        
        WaitForAsyncUtils.waitForFxEvents();
        
        // Verify error message is shown
        verifyThat("#errorLabel", hasText("Invalid username or password"));
    }

    @Test
    @Order(6)
    @DisplayName("Should authenticate doctor credentials")
    void testDoctorAuthentication(FxRobot robot) {
        robot.clickOn("#usernameField").write("doctor");
        robot.clickOn("#passwordField").write("doctor123");
        robot.clickOn("#loginButton");
        
        WaitForAsyncUtils.waitForFxEvents();
        
        Platform.runLater(() -> {
            User currentUser = SessionManager.getInstance().getCurrentUser();
            assertNotNull(currentUser);
            assertEquals("DOCTOR", currentUser.getRole());
        });
    }

    @Test
    @Order(7)
    @DisplayName("Should authenticate nurse credentials")
    void testNurseAuthentication(FxRobot robot) {
        robot.clickOn("#usernameField").write("nurse");
        robot.clickOn("#passwordField").write("nurse123");
        robot.clickOn("#loginButton");
        
        WaitForAsyncUtils.waitForFxEvents();
        
        Platform.runLater(() -> {
            User currentUser = SessionManager.getInstance().getCurrentUser();
            assertNotNull(currentUser);
            assertEquals("NURSE", currentUser.getRole());
        });
    }

    @Test
    @Order(8)
    @DisplayName("Database connection should be tested on startup")
    void testDatabaseConnection() {
        assertDoesNotThrow(() -> {
            DatabaseConnection.testConnection();
        });
    }

    @Test
    @Order(9)
    @DisplayName("Application properties should be loaded")
    void testApplicationPropertiesLoading() {
        assertNotNull(MainApp.getAppProperties());
        // Properties might be empty if file not found, but object should exist
        assertNotNull(MainApp.getAppName());
        assertNotNull(MainApp.getAppVersion());
    }

    @Test
    @Order(10)
    @DisplayName("Dashboard should load after successful login")
    void testDashboardLoading(FxRobot robot) {
        // Login first
        robot.clickOn("#usernameField").write("admin");
        robot.clickOn("#passwordField").write("admin123");
        robot.clickOn("#loginButton");
        
        WaitForAsyncUtils.waitForFxEvents();
        
        Platform.runLater(() -> {
            // Check if dashboard is loaded
            Scene scene = MainApp.getPrimaryStage().getScene();
            assertNotNull(scene);
            // Dashboard has larger dimensions than login
            assertTrue(scene.getWidth() > 500);
        });
    }
}