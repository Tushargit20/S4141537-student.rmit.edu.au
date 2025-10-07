package com.rmit.healthcare.controller;

import com.rmit.healthcare.model.Staff;
import com.rmit.healthcare.model.User;
import com.rmit.healthcare.util.SessionManager;
import com.rmit.healthcare.service.CareHome;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.animation.*;
import javafx.util.Duration;
import com.rmit.healthcare.MainApp;
import com.rmit.healthcare.dao.StaffDAO;
import com.rmit.healthcare.model.Staff;
import com.rmit.healthcare.service.CareHome;
import com.rmit.healthcare.util.SessionManager;
import java.net.URL;
import java.sql.SQLException;
import java.util.ResourceBundle;

/**
 * Controller for login screen.
 * Design Decision: Handles authentication and session management.
 */
public class LoginController implements Initializable {
    
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Button loginButton;
    @FXML private Label errorLabel;
    @FXML private VBox loginBox;
    @FXML private ProgressIndicator loadingIndicator;
    
    private StaffDAO staffDAO;
    
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        staffDAO = new StaffDAO();
        errorLabel.setVisible(false);
        loadingIndicator.setVisible(false);
        
        // Add enter key handler
        passwordField.setOnAction(e -> handleLogin());
        
        // Add animation to login box
        FadeTransition fadeIn = new FadeTransition(Duration.millis(1000), loginBox);
        fadeIn.setFromValue(0.0);
        fadeIn.setToValue(1.0);
        fadeIn.play();
    }
    
    @FXML
    private void handleLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();
        
        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter username and password");
            return;
        }
        
        errorLabel.setVisible(false);
        loadingIndicator.setVisible(true);
        loginButton.setDisable(true);
        
        // Authenticate in background
        new Thread(() -> {
            try {
                Thread.sleep(500); // Simulate network delay
                
                Staff staff = staffDAO.authenticate(username, password);
                
                javafx.application.Platform.runLater(() -> {
                    loadingIndicator.setVisible(false);
                    loginButton.setDisable(false);
                    
                    if (staff != null) {
                        // Start session with Staff object
                        SessionManager.getInstance().startSession(staff);
                        CareHome.getInstance().setCurrentUser(staff);
                        
                        // Log successful login
                        logLoginAttempt(staff.getId(), true);
                        
                        // Navigate to dashboard
                        MainApp.showDashboard();
                    } else {
                        showError("Invalid username or password");
                        logLoginAttempt(username, false);
                    }
                });
                
            } catch (Exception e) {
                javafx.application.Platform.runLater(() -> {
                    loadingIndicator.setVisible(false);
                    loginButton.setDisable(false);
                    showError("Connection error. Please try again.");
                });
            }
        }).start();
    }
    
    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        
        // Shake animation
        TranslateTransition shake = new TranslateTransition(Duration.millis(100), loginBox);
        shake.setByX(10);
        shake.setCycleCount(4);
        shake.setAutoReverse(true);
        shake.play();
    }
    
    private void logLoginAttempt(String userId, boolean success) {
        // Log login attempt for security audit
        try {
            String action = success ? "LOGIN_SUCCESS" : "LOGIN_FAILED";
            // Would log to action_logs table
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    @FXML
    private void handleForgotPassword() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Password Reset");
        alert.setHeaderText("Forgot Password");
        alert.setContentText("Please contact your system administrator to reset your password.");
        alert.showAndWait();
    }
}