package com.rmit.healthcare;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import com.rmit.healthcare.controller.DashboardController;
import com.rmit.healthcare.controller.LoginController;
import com.rmit.healthcare.controller.PatientController;
import com.rmit.healthcare.controller.StaffController;
import com.rmit.healthcare.dao.DatabaseConnection;
import com.rmit.healthcare.model.Manager;
import com.rmit.healthcare.model.Patient;
import com.rmit.healthcare.model.User;
import com.rmit.healthcare.service.CareHome;
import com.rmit.healthcare.service.DataPersistenceService;
import com.rmit.healthcare.util.SessionManager;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Properties;
import java.util.logging.Logger;
import java.util.logging.Level;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;
import javafx.scene.text.FontWeight;
import javafx.scene.layout.*;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tab;
import javafx.collections.ObservableList;
import javafx.collections.FXCollections;
import javafx.scene.Node;
/**
 * Main JavaFX Application class for RMIT Healthcare Management System.
 */
public class MainApp extends Application {
    
    private static final Logger LOGGER = Logger.getLogger(MainApp.class.getName());
    
    private static Stage primaryStage;
    private static Scene loginScene;
    private static Scene dashboardScene;
    private static Properties appProperties;
    
    // Application constants
    private static String APP_NAME = "RMIT Healthcare Management System";
    private static String APP_VERSION = "1.0.0";
    private static double LOGIN_WIDTH = 450;
    private static double LOGIN_HEIGHT = 350;
    private static double DASHBOARD_WIDTH = 1400;
    private static double DASHBOARD_HEIGHT = 900;
    
    @Override
    public void init() throws Exception {
        // Load application properties
        loadApplicationProperties();
        
        // Initialize database connection
        initializeDatabase();
        
        // Initialize services
        initializeServices();
        
        LOGGER.info(APP_NAME + " v" + APP_VERSION + " initializing...");
    }
    
    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage;
        
        // Configure primary stage
        configurePrimaryStage();
        
        // Load and show login screen
        showLoginScreen();
        
        // Show the stage
        primaryStage.show();
        
        LOGGER.info("Application started successfully");
    }
    
    /**
     * Load application properties from resources
     */
    private void loadApplicationProperties() {
        appProperties = new Properties();
        
        try (InputStream is = getClass().getClassLoader()
                .getResourceAsStream("application.properties")) {
            
            if (is != null) {
                appProperties.load(is);
                
                APP_NAME = appProperties.getProperty("app.name", APP_NAME);
                APP_VERSION = appProperties.getProperty("app.version", APP_VERSION);
                LOGIN_WIDTH = Double.parseDouble(
                    appProperties.getProperty("login.width", String.valueOf(LOGIN_WIDTH))
                );
                LOGIN_HEIGHT = Double.parseDouble(
                    appProperties.getProperty("login.height", String.valueOf(LOGIN_HEIGHT))
                );
                DASHBOARD_WIDTH = Double.parseDouble(
                    appProperties.getProperty("dashboard.width", String.valueOf(DASHBOARD_WIDTH))
                );
                DASHBOARD_HEIGHT = Double.parseDouble(
                    appProperties.getProperty("dashboard.height", String.valueOf(DASHBOARD_HEIGHT))
                );
                
                LOGGER.info("Application properties loaded successfully");
            } else {
                LOGGER.warning("application.properties not found, using default values");
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error loading application properties", e);
        }
    }
    
    /**
     * Initialize database connection
     */
    private void initializeDatabase() {
        try {
            // Test database connection
            if (DatabaseConnection.testConnection()) {
                LOGGER.info("Database connection successful");
            } else {
                showDatabaseError();
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Database initialization failed", e);
            showDatabaseError();
        }
    }
    
    /**
     * Initialize application services
     */
    private void initializeServices() {
        // Initialize CareHome service (Singleton)
        CareHome.getInstance();
        
        // Initialize DataPersistenceService
        DataPersistenceService.getInstance();
        
        LOGGER.info("Application services initialized");
    }
    
    /**
     * Configure the primary stage
     */
    private void configurePrimaryStage() {
        primaryStage.setTitle(APP_NAME);
        
        // Try to load application icon from resources
        try {
            InputStream iconStream = getClass().getResourceAsStream("/images/icon.png");
            if (iconStream != null) {
                primaryStage.getIcons().add(new Image(iconStream));
            }
        } catch (Exception e) {
            LOGGER.log(Level.INFO, "Application icon not found", e);
        }
        
        // Set stage properties
        primaryStage.setResizable(false);
        
        // Handle close request
        primaryStage.setOnCloseRequest(event -> {
            event.consume();
            handleExit();
        });
    }
    
    /**
     * Show login screen - with fallback to programmatic UI
     */
    public static void showLoginScreen() {
        try {
            LOGGER.info("Loading login screen...");
            
            // Try to load FXML from various possible locations
            URL fxmlUrl = MainApp.class.getResource("/fxml/login.fxml");
            
            if (fxmlUrl == null) {
                LOGGER.warning("login.fxml not found at /fxml/login.fxml, trying other locations...");
                
                // Try other possible locations
                String[] possiblePaths = {
                    "/login.fxml",
                    "fxml/login.fxml",
                    "../resources/fxml/login.fxml",
                    "../../resources/fxml/login.fxml"
                };
                
                for (String path : possiblePaths) {
                    fxmlUrl = MainApp.class.getResource(path);
                    if (fxmlUrl != null) {
                        LOGGER.info("Found login.fxml at: " + path);
                        break;
                    }
                }
            }
            
            if (fxmlUrl != null) {
                // Load FXML
                FXMLLoader loader = new FXMLLoader(fxmlUrl);
                Parent root = loader.load();
                
                // Create scene
                loginScene = new Scene(root, LOGIN_WIDTH, LOGIN_HEIGHT);
                
                // Load CSS if available
                URL cssUrl = MainApp.class.getResource("/css/style.css");
                if (cssUrl != null) {
                    loginScene.getStylesheets().add(cssUrl.toExternalForm());
                }
                
                // Set scene and show
                primaryStage.setScene(loginScene);
                primaryStage.centerOnScreen();
                
                LOGGER.info("Login screen loaded from FXML successfully");
            } else {
                // FXML not found, create programmatic UI
                LOGGER.warning("FXML not found, creating programmatic login screen");
                createProgrammaticLoginScreen();
            }
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to load login screen from FXML", e);
            e.printStackTrace();
            // Fallback to programmatic UI
            createProgrammaticLoginScreen();
        }
    }
    
    /**
     * Create login screen programmatically (fallback when FXML not found)
     */
    private static void createProgrammaticLoginScreen() {
        VBox root = new VBox(15);
        root.setPadding(new Insets(30));
        root.setAlignment(Pos.CENTER);
        root.setStyle("-fx-background-color: #f4f4f4;");
        
        // Title
        Label titleLabel = new Label("RMIT Healthcare System");
        titleLabel.setFont(Font.font("System", 24));
        titleLabel.setStyle("-fx-text-fill: #2c3e50;");
        
        Label subtitleLabel = new Label("Staff Login");
        subtitleLabel.setFont(Font.font("System", 16));
        subtitleLabel.setStyle("-fx-text-fill: #7f8c8d;");
        
        // Username field
        Label usernameLabel = new Label("Username:");
        TextField usernameField = new TextField();
        usernameField.setPromptText("Enter username");
        usernameField.setMaxWidth(250);
        
        // Password field
        Label passwordLabel = new Label("Password:");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Enter password");
        passwordField.setMaxWidth(250);
        
        // Error label
        Label errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: red;");
        errorLabel.setVisible(false);
        
        // Login button
        Button loginButton = new Button("Login");
        loginButton.setPrefWidth(150);
        loginButton.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; " +
                            "-fx-font-size: 14px; -fx-cursor: hand;");
        
        // Add hover effect
        loginButton.setOnMouseEntered(e -> 
            loginButton.setStyle("-fx-background-color: #2980b9; -fx-text-fill: white; " +
                                "-fx-font-size: 14px; -fx-cursor: hand;")
        );
        loginButton.setOnMouseExited(e -> 
            loginButton.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; " +
                                "-fx-font-size: 14px; -fx-cursor: hand;")
        );
        
        // Login action
        loginButton.setOnAction(e -> {
            String username = usernameField.getText().trim();
            String password = passwordField.getText();
            
            if (username.isEmpty() || password.isEmpty()) {
                errorLabel.setText("Please enter username and password");
                errorLabel.setVisible(true);
                return;
            }
            
            // Try to authenticate (hardcoded for testing)
            if (authenticateUser(username, password)) {
                LOGGER.info("Login successful for user: " + username);
                errorLabel.setVisible(false);
                
                // Create user object based on username
                User user = createUserFromUsername(username);
                SessionManager.getInstance().startSession(user);
                
                // Show dashboard
                showDashboard();
            } else {
                errorLabel.setText("Invalid username or password");
                errorLabel.setVisible(true);
                passwordField.clear();
            }
        });
        
        // Allow Enter key to login
        passwordField.setOnAction(e -> loginButton.fire());
        
        // Help text
        Label helpLabel = new Label("Default: admin/admin123 or nurse/nurse123");
        helpLabel.setStyle("-fx-font-size: 11px; -fx-text-fill: #95a5a6;");
        
        // Add all components to root
        root.getChildren().addAll(
            titleLabel,
            subtitleLabel,
            new VBox(5), // Spacer
            usernameLabel,
            usernameField,
            passwordLabel,
            passwordField,
            errorLabel,
            new VBox(5), // Spacer
            loginButton,
            new VBox(10), // Spacer
            helpLabel
        );
        
        // Create and set scene
        loginScene = new Scene(root, LOGIN_WIDTH, LOGIN_HEIGHT);
        primaryStage.setScene(loginScene);
        primaryStage.centerOnScreen();
        
        LOGGER.info("Programmatic login screen created successfully");
    }
    
    /**
     * Simple authentication (for testing when database not available)
     */
    private static boolean authenticateUser(String username, String password) {
        // Hardcoded users for testing
        return (username.equals("admin") && password.equals("admin123")) ||
               (username.equals("doctor") && password.equals("doctor123")) ||
               (username.equals("nurse") && password.equals("nurse123")) ||
               (username.equals("receptionist") && password.equals("recep123"));
    }
    
    /**
     * Create user object from username (for testing)
     */
    private static User createUserFromUsername(String username) {
        switch (username) {
            case "admin":
                return new User("1", "Administrator", "admin", "admin123", "ADMIN");
            case "doctor":
                return new User("2", "Dr. Smith", "doctor", "doctor123", "DOCTOR");
            case "nurse":
                return new User("3", "Nurse Johnson", "nurse", "nurse123", "NURSE");
            case "receptionist":
                return new User("4", "Reception Staff", "receptionist", "recep123", "RECEPTIONIST");
            default:
                return new User("999", username, username, "", "STAFF");
        }
    }
    
    /**
     * Show main dashboard
     */
    /**
     * Show main dashboard with full functionality
     */
    public static void showDashboard() {
        try {
            LOGGER.info("Loading dashboard...");
            
            // Create main container
            BorderPane root = new BorderPane();
            
            // Get current user
            User currentUser = SessionManager.getInstance().getCurrentUser();
            
            // Create top bar
            HBox topBar = new HBox(20);
            topBar.setPadding(new Insets(10));
            topBar.setAlignment(Pos.CENTER_LEFT);
            topBar.setStyle("-fx-background-color: #2c3e50;");
            
            Label welcomeLabel = new Label("Welcome, " + currentUser.getName());
            welcomeLabel.setFont(Font.font("System", 18));
            welcomeLabel.setStyle("-fx-text-fill: white;");
            
            Label roleLabel = new Label("Role: " + currentUser.getRole());
            roleLabel.setFont(Font.font("System", 14));
            roleLabel.setStyle("-fx-text-fill: #ecf0f1;");
            
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            
            Button logoutButton = new Button("Logout");
            logoutButton.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
            logoutButton.setOnAction(e -> {
                SessionManager.getInstance().endSession();
                showLoginScreen();
            });
            
            topBar.getChildren().addAll(welcomeLabel, roleLabel, spacer, logoutButton);
            root.setTop(topBar);
            
            // Create main content area with tabs
            TabPane mainTabPane = new TabPane();
            mainTabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
            
            // Dashboard Overview Tab
            Tab overviewTab = new Tab("Dashboard");
            overviewTab.setContent(createDashboardOverview());
            mainTabPane.getTabs().add(overviewTab);
            
            // Bed Management Tab
            Tab bedTab = new Tab("Bed Management");
            bedTab.setContent(createBedManagementView());
            mainTabPane.getTabs().add(bedTab);
            
            // Patients Tab
            Tab patientsTab = new Tab("Patients");
            patientsTab.setContent(createPatientsView());
            mainTabPane.getTabs().add(patientsTab);
            
            // Role-specific tabs
            if (currentUser.getRole().equals("DOCTOR")) {
                Tab prescriptionsTab = new Tab("Prescriptions");
                prescriptionsTab.setContent(createPrescriptionsView());
                mainTabPane.getTabs().add(prescriptionsTab);
            }
            
            if (currentUser.getRole().equals("NURSE")) {
                Tab medicationsTab = new Tab("Medications");
                medicationsTab.setContent(createMedicationsView());
                mainTabPane.getTabs().add(medicationsTab);
            }
            
            if (currentUser.getRole().equals("ADMIN")) {
                Tab staffTab = new Tab("Staff Management");
                staffTab.setContent(createStaffView());
                mainTabPane.getTabs().add(staffTab);
                
                Tab reportsTab = new Tab("Reports");
                reportsTab.setContent(createReportsView());
                mainTabPane.getTabs().add(reportsTab);
            }
            
            
            
            root.setCenter(mainTabPane);
            
            // Create and set scene
            dashboardScene = new Scene(root, DASHBOARD_WIDTH, DASHBOARD_HEIGHT);
            primaryStage.setScene(dashboardScene);
            primaryStage.centerOnScreen();
            
            // Update title
            primaryStage.setTitle(APP_NAME + " - " + currentUser.getName() + " (" + currentUser.getRole() + ")");
            
            LOGGER.info("Dashboard loaded successfully");
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Failed to load dashboard", e);
            showErrorDialog("Load Error", "Failed to load dashboard", e.getMessage());
        }
    }

    // Add these helper methods to create different views:

    private static Node createDashboardOverview() {
        VBox overview = new VBox(20);
        overview.setPadding(new Insets(20));
        overview.setAlignment(Pos.TOP_CENTER);
        
        Label titleLabel = new Label("Healthcare Management System");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        
        // Statistics grid
        GridPane statsGrid = new GridPane();
        statsGrid.setHgap(20);
        statsGrid.setVgap(20);
        statsGrid.setAlignment(Pos.CENTER);
        
        // Create stat cards
        VBox patientsCard = createStatCard("Total Patients", "45", "#3498db");
        VBox bedsCard = createStatCard("Available Beds", "12", "#2ecc71");
        VBox staffCard = createStatCard("Staff On Duty", "18", "#9b59b6");
        VBox alertsCard = createStatCard("Pending Tasks", "5", "#e74c3c");
        
        statsGrid.add(patientsCard, 0, 0);
        statsGrid.add(bedsCard, 1, 0);
        statsGrid.add(staffCard, 0, 1);
        statsGrid.add(alertsCard, 1, 1);
        
        overview.getChildren().addAll(titleLabel, statsGrid);
        
        return overview;
    }

    private static VBox createStatCard(String title, String value, String color) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(20));
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(200);
        card.setPrefHeight(150);
        card.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 10;");
        
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: white; -fx-font-size: 14;");
        
        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-text-fill: white; -fx-font-size: 36; -fx-font-weight: bold;");
        
        card.getChildren().addAll(titleLabel, valueLabel);
        
        return card;
    }

    private static Node createBedManagementView() {
        VBox bedView = new VBox(10);
        bedView.setPadding(new Insets(20));
        
        Label title = new Label("Bed Management");
        title.setFont(Font.font("System", FontWeight.BOLD, 20));
        
        // Create ward visualization
        HBox wardsContainer = new HBox(20);
        
        // Ward 1
        VBox ward1 = new VBox(10);
        ward1.setPadding(new Insets(10));
        ward1.setStyle("-fx-border-color: #34495e; -fx-border-radius: 5;");
        Label ward1Label = new Label("Ward 1 - General");
        ward1Label.setFont(Font.font("System", FontWeight.BOLD, 14));
        
        GridPane ward1Grid = new GridPane();
        ward1Grid.setHgap(10);
        ward1Grid.setVgap(10);
        
        for (int i = 0; i < 12; i++) {
            Rectangle bed = new Rectangle(40, 30);
            bed.setArcWidth(5);
            bed.setArcHeight(5);
            
            // Random bed status for demo
            if (Math.random() > 0.3) {
                bed.setFill(Math.random() > 0.5 ? Color.LIGHTBLUE : Color.PINK);
            } else {
                bed.setFill(Color.WHITE);
            }
            bed.setStroke(Color.BLACK);
            
            ward1Grid.add(bed, i % 4, i / 4);
        }
        
        ward1.getChildren().addAll(ward1Label, ward1Grid);
        
        // Ward 2
        VBox ward2 = new VBox(10);
        ward2.setPadding(new Insets(10));
        ward2.setStyle("-fx-border-color: #34495e; -fx-border-radius: 5;");
        Label ward2Label = new Label("Ward 2 - ICU");
        ward2Label.setFont(Font.font("System", FontWeight.BOLD, 14));
        
        GridPane ward2Grid = new GridPane();
        ward2Grid.setHgap(10);
        ward2Grid.setVgap(10);
        
        for (int i = 0; i < 8; i++) {
            Rectangle bed = new Rectangle(40, 30);
            bed.setArcWidth(5);
            bed.setArcHeight(5);
            
            if (Math.random() > 0.4) {
                bed.setFill(Color.YELLOW);
            } else {
                bed.setFill(Color.WHITE);
            }
            bed.setStroke(Color.BLACK);
            
            ward2Grid.add(bed, i % 4, i / 4);
        }
        
        ward2.getChildren().addAll(ward2Label, ward2Grid);
        
        wardsContainer.getChildren().addAll(ward1, ward2);
        
        // Legend
        HBox legend = new HBox(20);
        legend.setPadding(new Insets(10));
        legend.getChildren().addAll(
            createLegendItem(Color.WHITE, "Available"),
            createLegendItem(Color.LIGHTBLUE, "Male Patient"),
            createLegendItem(Color.PINK, "Female Patient"),
            createLegendItem(Color.YELLOW, "ICU")
        );
        
        bedView.getChildren().addAll(title, wardsContainer, legend);
        
        return bedView;
    }

    private static HBox createLegendItem(Color color, String text) {
        HBox item = new HBox(5);
        Rectangle rect = new Rectangle(20, 15);
        rect.setFill(color);
        rect.setStroke(Color.BLACK);
        Label label = new Label(text);
        item.getChildren().addAll(rect, label);
        return item;
    }

    private static Node createPatientsView() {
        try {
            // Ensure we have a logged-in user
            if (SessionManager.getInstance().getCurrentStaff() == null) {
                // Create and set a default manager
                Manager defaultManager = new Manager(
                    "MGR001", 
                    "Admin Manager", 
                    45, 
                    "M", 
                    "admin", 
                    "admin123"
                );
                defaultManager.setDepartment("Administration");
                
                // Use the fixed setCurrentStaff method
                SessionManager.getInstance().setCurrentStaff(defaultManager);
                
                // Also set in CareHome
                CareHome.getInstance().setCurrentUser(defaultManager);
                
                System.out.println("Created default manager for Patient Management");
            }
            
            // Load Patient.fxml
            FXMLLoader loader = new FXMLLoader();
            URL fxmlUrl = MainApp.class.getResource("/fxml/Patient.fxml");
            
            if (fxmlUrl != null) {
                System.out.println("Loading Patient.fxml from: " + fxmlUrl);
                loader.setLocation(fxmlUrl);
                
                // Load the FXML
                Parent patientView = loader.load();
                
                // Get the controller
                PatientController controller = loader.getController();
                if (controller != null) {
                    System.out.println("PatientController loaded successfully");
                }
                
                return patientView;
                
            } else {
                System.err.println("Patient.fxml not found!");
                return createFallbackPatientView();
            }
            
        } catch (Exception e) {
            System.err.println("Error loading Patient.fxml: " + e.getMessage());
            e.printStackTrace();
            return createFallbackPatientView();
        }
    }

    private static Node createFallbackPatientView() {
        VBox view = new VBox(20);
        view.setPadding(new Insets(20));
        
        Label title = new Label("Patient Management");
        title.setFont(Font.font("System", FontWeight.BOLD, 24));
        
        // Create working admit button even without FXML
        Button admitButton = new Button("➕ Admit New Patient");
        admitButton.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white; " +
                             "-fx-font-size: 14px; -fx-padding: 10px 20px;");
        
        admitButton.setOnAction(e -> {
            // Simple admission dialog
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Quick Admit");
            dialog.setHeaderText("Admit New Patient");
            dialog.setContentText("Patient Name:");
            
            dialog.showAndWait().ifPresent(name -> {
                String patientId = "PAT" + (System.currentTimeMillis() % 10000);
                
                // Create patient
                Patient patient = new Patient(patientId, name, 65, "M", "General checkup", false);
                
                // Show success
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Success");
                alert.setContentText("Patient " + name + " (ID: " + patientId + ") admitted!");
                alert.showAndWait();
            });
        });
        
        // Create simple patient list
        ListView<String> patientListView = new ListView<>();
        patientListView.getItems().addAll(
            "PAT001 - John Smith (Active)",
            "PAT002 - Mary Johnson (Active)",
            "PAT003 - Robert Brown (Discharged)"
        );
        patientListView.setPrefHeight(300);
        
        Label info = new Label("Patient.fxml not loaded - using fallback view");
        info.setStyle("-fx-text-fill: orange;");
        
        view.getChildren().addAll(title, admitButton, info, patientListView);
        return view;
    }

    private static Node createPrescriptionsView() {
        VBox prescView = new VBox(10);
        prescView.setPadding(new Insets(20));
        
        Label title = new Label("Prescriptions");
        title.setFont(Font.font("System", FontWeight.BOLD, 20));
        
        Button newPrescButton = new Button("New Prescription");
        newPrescButton.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");
        
        TextArea prescArea = new TextArea();
        prescArea.setPromptText("Enter prescription details...");
        prescArea.setPrefRowCount(10);
        
        prescView.getChildren().addAll(title, newPrescButton, prescArea);
        
        return prescView;
    }

    private static Node createMedicationsView() {
        VBox medView = new VBox(10);
        medView.setPadding(new Insets(20));
        
        Label title = new Label("Medication Administration");
        title.setFont(Font.font("System", FontWeight.BOLD, 20));
        
        Label pendingLabel = new Label("Pending Medications: 5");
        
        Button administerButton = new Button("Administer Medication");
        administerButton.setStyle("-fx-background-color: #16a085; -fx-text-fill: white;");
        
        medView.getChildren().addAll(title, pendingLabel, administerButton);
        
        return medView;
    }

    private static Node createStaffView() {
        try {
            System.out.println("=== Attempting to load Staff.fxml ===");
            
            // Set up the manager in session BEFORE loading FXML
            Manager testManager = new Manager("MGR001", "Admin Manager", 45, "M", "admin", "admin123");
            testManager.setDepartment("Administration");
            SessionManager.getInstance().setCurrentStaff(testManager);
            System.out.println("Manager set in session: " + testManager.getName());
            
            // Try to load Staff.fxml
            URL fxmlUrl = MainApp.class.getResource("/fxml/Staff.fxml");
            
            if (fxmlUrl == null) {
                System.err.println("ERROR: Staff.fxml not found at /fxml/Staff.fxml");
                System.err.println("Classpath: " + System.getProperty("java.class.path"));
                
                // Try alternative paths
                String[] paths = {"/Staff.fxml", "Staff.fxml", "fxml/Staff.fxml"};
                for (String path : paths) {
                    fxmlUrl = MainApp.class.getResource(path);
                    if (fxmlUrl != null) {
                        System.out.println("Found at alternative path: " + path);
                        break;
                    }
                }
            }
            
            if (fxmlUrl != null) {
                System.out.println("Loading Staff.fxml from: " + fxmlUrl);
                
                FXMLLoader loader = new FXMLLoader(fxmlUrl);
                Parent staffView = loader.load();
                
                // Verify controller loaded
                StaffController controller = loader.getController();
                if (controller != null) {
                    System.out.println("StaffController loaded successfully!");
                } else {
                    System.err.println("WARNING: StaffController is null!");
                }
                
                return staffView;
            } else {
                throw new Exception("Staff.fxml not found in any location");
            }
            
        } catch (Exception e) {
            System.err.println("ERROR loading Staff.fxml: " + e.getMessage());
            e.printStackTrace();
            
            // Return fallback view
            return createFallbackStaffView();
        }
    }

    private static Node createFallbackStaffView() {
        System.out.println("=== Using fallback Staff view (FXML not loaded) ===");
        
        VBox staffView = new VBox(15);
        staffView.setPadding(new Insets(20));
        
        Label title = new Label("Staff Management (Fallback - FXML Not Loaded)");
        title.setFont(Font.font("System", FontWeight.BOLD, 20));
        title.setStyle("-fx-text-fill: red;");
        
        Label errorLabel = new Label("Staff.fxml could not be loaded. Check console for errors.");
        errorLabel.setStyle("-fx-text-fill: orange;");
        
        Button testButton = new Button("Test Add Staff Dialog");
        testButton.setOnAction(e -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("FXML Not Loaded");
            alert.setContentText("Staff.fxml is not loading. Please check:\n" +
                "1. File exists at src/main/resources/fxml/Staff.fxml\n" +
                "2. Run 'mvn clean compile' to rebuild\n" +
                "3. Check console for specific errors");
            alert.showAndWait();
        });
        
        staffView.getChildren().addAll(title, errorLabel, testButton);
        return staffView;
    }
    
    
 static Node createReportsView() {
        VBox reportsView = new VBox(10);
        reportsView.setPadding(new Insets(20));
        
        Label title = new Label("Reports & Analytics");
        title.setFont(Font.font("System", FontWeight.BOLD, 20));
        
        Button generateButton = new Button("Generate Report");
        generateButton.setStyle("-fx-background-color: #34495e; -fx-text-fill: white;");
        
        reportsView.getChildren().addAll(title, generateButton);
        
        return reportsView;
    }
    
    /**
     * Handle application exit
     */
    private void handleExit() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Exit Confirmation");
        alert.setHeaderText("Exit " + APP_NAME + "?");
        alert.setContentText("Are you sure you want to exit the application?");
        
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                cleanup();
                Platform.exit();
                System.exit(0);
            }
        });
    }
    
    /**
     * Cleanup resources before exit
     */
    private void cleanup() {
        try {
            LOGGER.info("Cleaning up resources...");
            
            // Clear session
            SessionManager.getInstance().endSession();
            
            // Save any pending data
            DataPersistenceService.getInstance().saveSystemState(
                CareHome.getInstance().getWards(),
                CareHome.getInstance().getAllActivePatients(),
                CareHome.getInstance().getAllStaff()
            );
            
            // Close database connection
            DatabaseConnection.getInstance().closeConnection();
            
            LOGGER.info("Cleanup completed");
            
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Error during cleanup", e);
        }
    }
    
    /**
     * Show database connection error
     */
    private void showDatabaseError() {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Database Warning");
            alert.setHeaderText("Database connection issue");
            alert.setContentText(
                "Could not connect to database. Running in offline mode.\n" +
                "Some features may be limited."
            );
            alert.showAndWait();
        });
    }
    
    /**
     * Show error dialog
     */
    public static void showErrorDialog(String title, String header, String content) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(header);
            alert.setContentText(content);
            alert.showAndWait();
        });
    }
    
    /**
     * Show information dialog
     */
    public static void showInfoDialog(String title, String header, String content) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(header);
            alert.setContentText(content);
            alert.showAndWait();
        });
    }
    
    /**
     * Show warning dialog
     */
    public static void showWarningDialog(String title, String header, String content) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle(title);
            alert.setHeaderText(header);
            alert.setContentText(content);
            alert.showAndWait();
        });
    }
    
    /**
     * Get primary stage
     */
    public static Stage getPrimaryStage() {
        return primaryStage;
    }
    
    /**
     * Get application properties
     */
    public static Properties getAppProperties() {
        return appProperties;
    }
    
    /**
     * Get application name
     */
    public static String getAppName() {
        return APP_NAME;
    }
    
    /**
     * Get application version
     */
    public static String getAppVersion() {
        return APP_VERSION;
    }
    
    /**
     * Main method - entry point
     */
    public static void main(String[] args) {
        // Configure logging
        System.setProperty("java.util.logging.SimpleFormatter.format",
            "[%1$tF %1$tT] [%4$-7s] %5$s %n");
        
        LOGGER.info("Starting " + APP_NAME + " v" + APP_VERSION);
        LOGGER.info("Java Version: " + System.getProperty("java.version"));
        LOGGER.info("JavaFX Version: " + System.getProperty("javafx.version"));
        LOGGER.info("Operating System: " + System.getProperty("os.name"));
        
        // Launch JavaFX application
        launch(args);
    }
    
    @Override
    public void stop() throws Exception {
        LOGGER.info("Application stopping...");
        cleanup();
        super.stop();
    }
}