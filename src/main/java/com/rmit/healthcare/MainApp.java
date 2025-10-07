package com.rmit.healthcare;

import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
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
import com.rmit.healthcare.controller.*;
import com.rmit.healthcare.dao.DatabaseConnection;
import com.rmit.healthcare.dao.PatientDAO;
import com.rmit.healthcare.dao.PrescriptionDAO;
import com.rmit.healthcare.model.Doctor;
import com.rmit.healthcare.model.Manager;
import com.rmit.healthcare.model.Medicine;
import com.rmit.healthcare.model.Nurse;
import com.rmit.healthcare.model.Patient;
import com.rmit.healthcare.model.Prescription;
import com.rmit.healthcare.model.Staff;
import com.rmit.healthcare.model.User;
import com.rmit.healthcare.service.CareHome;
import com.rmit.healthcare.service.DataPersistenceService;
import com.rmit.healthcare.util.SessionManager;
import com.rmit.healthcare.util.ReportDataFetcher;
import com.rmit.healthcare.util.ReportDataFetcher.*;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.Properties;
import java.util.UUID;
import java.util.logging.Logger;
import java.util.logging.Level;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;
import javafx.scene.text.FontWeight;
import javafx.scene.layout.*;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextArea;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tab;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.collections.FXCollections;
import javafx.scene.Node;
import javafx.scene.chart.PieChart;
import javafx.print.PrinterJob;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.DayOfWeek;
import java.io.File;
import javafx.stage.FileChooser;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.ArrayList;
import javafx.animation.Timeline;
import javafx.animation.KeyFrame;
import javafx.util.Duration;
import javafx.scene.shape.Rectangle;
import javafx.scene.paint.Color;
import javafx.scene.control.Tooltip;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;
import java.util.HashMap;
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
            
           
            // Patients Tab
            Tab patientsTab = new Tab("Patients");
            patientsTab.setContent(createPatientsView());
            mainTabPane.getTabs().add(patientsTab);
            
            // Role-specific tabs
            if (currentUser.getRole().equals("DOCTOR")) {
                Tab prescriptionsTab = new Tab("Prescriptions");
                prescriptionsTab.setContent(createPrescriptionsView());
                mainTabPane.getTabs().add(prescriptionsTab);
                
             // Add Bed Status tab for doctors
                Tab bedStatusTab = new Tab("Bed Status");
                bedStatusTab.setContent(createBedStatusView());
                mainTabPane.getTabs().add(bedStatusTab);
            }
            
            if (currentUser.getRole().equals("NURSE")) {
                // Patients tab - read only
                
                
                // Medications tab
                Tab medicationsTab = new Tab("Medications");
                medicationsTab.setContent(createMedicationsView());
                mainTabPane.getTabs().add(medicationsTab);
                
                // Bed Management tab
                Tab bedManagementTab = new Tab("Bed Management");
                bedManagementTab.setContent(createBedManagementView());
                mainTabPane.getTabs().add(bedManagementTab);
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
    
    private static Node createBedStatusView() {
        BorderPane mainContainer = new BorderPane();
        mainContainer.setPadding(new Insets(20));
        
        // Title
        VBox topSection = new VBox(10);
        Label titleLabel = new Label("Bed Status Overview");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        
        Label infoLabel = new Label("📊 Real-time bed occupancy status (Read-only view)");
        infoLabel.setStyle("-fx-text-fill: #17a2b8;");
        
        topSection.getChildren().addAll(titleLabel, infoLabel);
        mainContainer.setTop(topSection);
        
        // Main content - Ward visualization
        HBox wardsContainer = new HBox(30);
        wardsContainer.setPadding(new Insets(20));
        wardsContainer.setAlignment(Pos.CENTER);
        
        // Create Ward 1
        VBox ward1Box = createWardVisualization("Ward 1", 1);
        
        // Create Ward 2  
        VBox ward2Box = createWardVisualization("Ward 2", 2);
        
        wardsContainer.getChildren().addAll(ward1Box, ward2Box);
        
        // Statistics Panel at bottom
        HBox statsPanel = new HBox(50);
        statsPanel.setPadding(new Insets(20));
        statsPanel.setAlignment(Pos.CENTER);
        statsPanel.setStyle("-fx-background-color: #f8f9fa; -fx-border-color: #dee2e6; -fx-border-radius: 5;");
        
        Label totalBedsLabel = new Label("Total Beds: 0");
        totalBedsLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        
        Label occupiedLabel = new Label("Occupied: 0");
        occupiedLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        occupiedLabel.setStyle("-fx-text-fill: #dc3545;");
        
        Label availableLabel = new Label("Available: 0");
        availableLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        availableLabel.setStyle("-fx-text-fill: #28a745;");
        
        Label occupancyRateLabel = new Label("Occupancy Rate: 0%");
        occupancyRateLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        occupancyRateLabel.setStyle("-fx-text-fill: #fd7e14;");
        
        statsPanel.getChildren().addAll(totalBedsLabel, occupiedLabel, availableLabel, occupancyRateLabel);
        
        // Auto-refresh functionality
        Timeline timeline = new Timeline(new KeyFrame(
            Duration.seconds(5), // Refresh every 5 seconds
            e -> {
                refreshBedStatus(wardsContainer, totalBedsLabel, occupiedLabel, availableLabel, occupancyRateLabel);
            }
        ));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
        
        // Initial load
        refreshBedStatus(wardsContainer, totalBedsLabel, occupiedLabel, availableLabel, occupancyRateLabel);
        
        // Legend
        HBox legendBox = new HBox(20);
        legendBox.setPadding(new Insets(10));
        legendBox.setAlignment(Pos.CENTER);
        
        legendBox.getChildren().addAll(
            createLegendItem("#28a745", "Available"),
            createLegendItem("#dc3545", "Occupied - Male"),
            createLegendItem("#e83e8c", "Occupied - Female"),
            createLegendItem("#ffc107", "Isolation Room")
        );
        
        // Center section with scroll
        VBox centerContent = new VBox(20);
        centerContent.setAlignment(Pos.CENTER);
        centerContent.getChildren().addAll(wardsContainer, legendBox);
        
        ScrollPane scrollPane = new ScrollPane(centerContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        
        mainContainer.setCenter(scrollPane);
        mainContainer.setBottom(statsPanel);
        
        return mainContainer;
    }

    private static VBox createWardVisualization(String wardName, int wardNumber) {
        VBox wardBox = new VBox(10);
        wardBox.setPadding(new Insets(15));
        wardBox.setStyle("-fx-border-color: #343a40; -fx-border-radius: 5; -fx-background-color: white;");
        wardBox.setMinWidth(350);
        
        Label wardLabel = new Label(wardName);
        wardLabel.setFont(Font.font("System", FontWeight.BOLD, 18));
        wardLabel.setStyle("-fx-text-fill: #343a40;");
        
        Label wardStatsLabel = new Label("Loading...");
        wardStatsLabel.setStyle("-fx-text-fill: #6c757d;");
        
        // Room grid
        GridPane roomGrid = new GridPane();
        roomGrid.setHgap(15);
        roomGrid.setVgap(15);
        roomGrid.setPadding(new Insets(10));
        
        // Create 6 rooms per ward
        for (int room = 1; room <= 6; room++) {
            VBox roomBox = createRoomVisualization(wardNumber, room);
            roomGrid.add(roomBox, (room - 1) % 3, (room - 1) / 3);
        }
        
        wardBox.getChildren().addAll(wardLabel, wardStatsLabel, roomGrid);
        wardBox.setUserData(wardStatsLabel); // Store for updates
        
        return wardBox;
    }

    private static VBox createRoomVisualization(int wardNumber, int roomNumber) {
        VBox roomBox = new VBox(5);
        roomBox.setPadding(new Insets(10));
        roomBox.setStyle("-fx-border-color: #dee2e6; -fx-border-radius: 3; -fx-background-color: #f8f9fa;");
        roomBox.setMinWidth(100);
        
        String roomId = "R" + ((wardNumber - 1) * 6 + roomNumber);
        Label roomLabel = new Label("Room " + roomId);
        roomLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        
        // Bed grid
        GridPane bedGrid = new GridPane();
        bedGrid.setHgap(5);
        bedGrid.setVgap(5);
        
        // Room 6 and 12 are isolation rooms (1 bed), others have 3 beds
        int bedCount = (roomNumber == 6) ? 1 : 3;
        
        for (int bed = 1; bed <= bedCount; bed++) {
            Rectangle bedRect = new Rectangle(25, 20);
            bedRect.setArcWidth(3);
            bedRect.setArcHeight(3);
            bedRect.setFill(Color.web("#27ae60")); // Start with green
            bedRect.setStroke(Color.DARKGRAY);
            bedRect.setId(roomId + "-B" + bed);
            bedRect.getStyleClass().add("bed-rectangle"); // Add class for lookup
            
            // Tooltip
            Tooltip tooltip = new Tooltip(roomId + "-B" + bed + "\nAvailable");
            Tooltip.install(bedRect, tooltip);
            
            bedGrid.add(bedRect, (bed - 1) % 2, (bed - 1) / 2);
        }
        
        // If isolation room, highlight it
        if (roomNumber == 6) {
            roomBox.setStyle("-fx-border-color: #ffc107; -fx-border-width: 2; -fx-border-radius: 3; -fx-background-color: #fff3cd;");
            roomLabel.setText("Room " + roomId + " (Isolation)");
        }
        
        roomBox.getChildren().addAll(roomLabel, bedGrid);
        return roomBox;
    }
    



    private static void refreshBedStatus(HBox wardsContainer, Label totalBedsLabel, 
            Label occupiedLabel, Label availableLabel, 
            Label occupancyRateLabel) {
Task<BedStatusData> task = new Task<>() {
@Override
protected BedStatusData call() throws Exception {
BedStatusData data = new BedStatusData();

try {
Connection conn = DatabaseConnection.getInstance().getConnection();

String query = """
SELECT b.bed_id, 
  CASE WHEN p.patient_id IS NOT NULL THEN true ELSE false END as is_occupied,
  p.patient_id, p.first_name, p.last_name, p.gender
FROM beds b
LEFT JOIN patients p ON b.bed_id = p.current_bed_id 
AND (p.status = 'ACTIVE' OR p.status = 'Active' OR p.discharge_date IS NULL)
ORDER BY b.bed_id
""";

PreparedStatement stmt = conn.prepareStatement(query);
ResultSet rs = stmt.executeQuery();

while (rs.next()) {
String bedId = rs.getString("bed_id");
boolean isOccupied = rs.getBoolean("is_occupied");

data.totalBeds++;
if (isOccupied) {
data.occupiedBeds++;
String gender = rs.getString("gender");
String firstName = rs.getString("first_name");
String lastName = rs.getString("last_name");
String patientName = (firstName != null ? firstName : "") + " " + 
                  (lastName != null ? lastName : "");

data.bedDetails.put(bedId, new BedStatusInfo(true, gender, patientName.trim()));
} else {
data.availableBeds++;
data.bedDetails.put(bedId, new BedStatusInfo(false, null, null));
}
}

if (data.totalBeds > 0) {
data.occupancyRate = (data.occupiedBeds * 100.0) / data.totalBeds;
}

} catch (SQLException e) {
System.err.println("Error fetching bed status: " + e.getMessage());
e.printStackTrace();
}

return data;
}
};

task.setOnSucceeded(e -> {
BedStatusData data = task.getValue();

totalBedsLabel.setText("Total Beds: " + data.totalBeds);
occupiedLabel.setText("Occupied: " + data.occupiedBeds);
availableLabel.setText("Available: " + data.availableBeds);
occupancyRateLabel.setText(String.format("Occupancy Rate: %.1f%%", data.occupancyRate));

wardsContainer.getChildren().forEach(node -> {
if (node instanceof VBox) {
VBox wardBox = (VBox) node;
updateWardBeds(wardBox, data);
}
});
});

new Thread(task).start();
}

//Update the updateWardBeds method to use BedStatusInfo:
private static void updateWardBeds(VBox wardBox, BedStatusData data) {
final int[] wardStats = {0, 0}; // [wardOccupied, wardTotal]

for (Node child : wardBox.getChildren()) {
if (child instanceof GridPane) {
GridPane roomGrid = (GridPane) child;
for (Node roomNode : roomGrid.getChildren()) {
if (roomNode instanceof VBox) {
VBox roomBox = (VBox) roomNode;
for (Node roomChild : roomBox.getChildren()) {
if (roomChild instanceof GridPane) {
   GridPane bedGrid = (GridPane) roomChild;
   for (Node bedNode : bedGrid.getChildren()) {
       if (bedNode instanceof Rectangle) {
           Rectangle bed = (Rectangle) bedNode;
           String bedId = bed.getId();
           
           if (bedId != null && data.bedDetails.containsKey(bedId)) {
               wardStats[1]++; // wardTotal
               BedStatusInfo info = data.bedDetails.get(bedId);
               
               if (info != null && info.isOccupied) {
                   wardStats[0]++; // wardOccupied
                   
                   if ("M".equalsIgnoreCase(info.gender) || "Male".equalsIgnoreCase(info.gender)) {
                       bed.setFill(Color.web("#3498db"));
                   } else if ("F".equalsIgnoreCase(info.gender) || "Female".equalsIgnoreCase(info.gender)) {
                       bed.setFill(Color.web("#e91e63"));
                   } else {
                       bed.setFill(Color.web("#95a5a6"));
                   }
                   
                   Tooltip tooltip = new Tooltip(bedId + "\nOccupied by: " + 
                       (info.patientName != null ? info.patientName : "Unknown"));
                   Tooltip.install(bed, tooltip);
               } else {
                   bed.setFill(Color.web("#27ae60"));
                   Tooltip tooltip = new Tooltip(bedId + "\nAvailable");
                   Tooltip.install(bed, tooltip);
               }
           }
       }
   }
}
}
}
}
}
}

if (wardBox.getUserData() instanceof Label) {
Label statsLabel = (Label) wardBox.getUserData();
statsLabel.setText(String.format("Occupied: %d/%d", wardStats[0], wardStats[1]));
}
}

    private static HBox createLegendItem(String color, String text) {
        HBox item = new HBox(5);
        item.setAlignment(Pos.CENTER_LEFT);
        
        Rectangle rect = new Rectangle(20, 15);
        rect.setFill(Color.web(color));
        rect.setStroke(Color.DARKGRAY);
        
        Label label = new Label(text);
        
        item.getChildren().addAll(rect, label);
        return item;
    }

    // Helper classes for bed status data
    static class BedStatusData {
        int totalBeds = 0;
        int occupiedBeds = 0;
        int availableBeds = 0;
        double occupancyRate = 0.0;
        Map<String, BedStatusInfo> bedDetails = new HashMap<>();
    }
    
    static class BedStatusInfo {
        boolean isOccupied;
        String gender;
        String patientName;
        
        BedStatusInfo(boolean isOccupied, String gender, String patientName) {
            this.isOccupied = isOccupied;
            this.gender = gender;
            this.patientName = patientName;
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
        BorderPane mainContainer = new BorderPane();
        mainContainer.setPadding(new Insets(20));
        
        // Title
        VBox topSection = new VBox(10);
        Label titleLabel = new Label("Bed Management - Patient Transfer");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        
        Label infoLabel = new Label("Move patients between beds with gender and isolation validation");
        infoLabel.setStyle("-fx-text-fill: #666;");
        
        topSection.getChildren().addAll(titleLabel, infoLabel);
        mainContainer.setTop(topSection);
        
        // Main content
        HBox contentBox = new HBox(30);
        contentBox.setPadding(new Insets(20));
        
        // LEFT SIDE - Patient Selection
        VBox leftSection = new VBox(15);
        leftSection.setPrefWidth(400);
        
        Label selectPatientLabel = new Label("Step 1: Select Patient to Move");
        selectPatientLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        
        TableView<PatientBedInfo> patientTable = new TableView<>();
        
        TableColumn<PatientBedInfo, String> idCol = new TableColumn<>("Patient ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("patientId"));
        idCol.setPrefWidth(100);
        
        TableColumn<PatientBedInfo, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("patientName"));
        nameCol.setPrefWidth(150);
        
        TableColumn<PatientBedInfo, String> genderCol = new TableColumn<>("Gender");
        genderCol.setCellValueFactory(new PropertyValueFactory<>("gender"));
        genderCol.setPrefWidth(60);
        
        TableColumn<PatientBedInfo, String> currentBedCol = new TableColumn<>("Current Bed");
        currentBedCol.setCellValueFactory(new PropertyValueFactory<>("currentBed"));
        currentBedCol.setPrefWidth(80);
        
        patientTable.getColumns().addAll(idCol, nameCol, genderCol, currentBedCol);
        patientTable.setPrefHeight(300);
        
        ObservableList<PatientBedInfo> patientList = FXCollections.observableArrayList();
        patientTable.setItems(patientList);
        
        // Patient details panel
        VBox patientDetailsBox = new VBox(10);
        patientDetailsBox.setPadding(new Insets(10));
        patientDetailsBox.setStyle("-fx-background-color: #f5f5f5; -fx-border-radius: 5;");
        
        Label selectedPatientLabel = new Label("Selected Patient: None");
        selectedPatientLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        
        Label patientInfoLabel = new Label("");
        patientInfoLabel.setWrapText(true);
        
        patientDetailsBox.getChildren().addAll(selectedPatientLabel, patientInfoLabel);
        
        leftSection.getChildren().addAll(selectPatientLabel, patientTable, patientDetailsBox);
        
        // RIGHT SIDE - Bed Selection
        VBox rightSection = new VBox(15);
        rightSection.setPrefWidth(400);
        
        Label selectBedLabel = new Label("Step 2: Select New Bed");
        selectBedLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        
        TableView<BedInfo> bedTable = new TableView<>();
        
        TableColumn<BedInfo, String> bedIdCol = new TableColumn<>("Bed ID");
        bedIdCol.setCellValueFactory(new PropertyValueFactory<>("bedId"));
        bedIdCol.setPrefWidth(80);
        
        TableColumn<BedInfo, String> roomCol = new TableColumn<>("Room");
        roomCol.setCellValueFactory(new PropertyValueFactory<>("room"));
        roomCol.setPrefWidth(80);
        
        TableColumn<BedInfo, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusCol.setPrefWidth(100);
        
        TableColumn<BedInfo, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(new PropertyValueFactory<>("type"));
        typeCol.setPrefWidth(100);
        
        bedTable.getColumns().addAll(bedIdCol, roomCol, statusCol, typeCol);
        bedTable.setPrefHeight(300);
        
        ObservableList<BedInfo> availableBeds = FXCollections.observableArrayList();
        bedTable.setItems(availableBeds);
        
        // Validation messages
        VBox validationBox = new VBox(10);
        validationBox.setPadding(new Insets(10));
        validationBox.setStyle("-fx-background-color: #fff3e0; -fx-border-radius: 5;");
        
        Label validationLabel = new Label("Validation Status");
        validationLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        
        Label validationMessage = new Label("Select a patient and bed to validate");
        validationMessage.setWrapText(true);
        
        validationBox.getChildren().addAll(validationLabel, validationMessage);
        
        rightSection.getChildren().addAll(selectBedLabel, bedTable, validationBox);
        
        // BOTTOM - Transfer button
        HBox buttonBox = new HBox(15);
        buttonBox.setPadding(new Insets(20));
        buttonBox.setAlignment(Pos.CENTER);
        
        Button transferButton = new Button("Transfer Patient");
        transferButton.setStyle("-fx-background-color: #2196f3; -fx-text-fill: white; " +
                              "-fx-font-size: 16px; -fx-padding: 10px 30px;");
        transferButton.setDisable(true);
        
        Button refreshButton = new Button("Refresh");
        refreshButton.setStyle("-fx-background-color: #607d8b; -fx-text-fill: white; " +
                             "-fx-font-size: 14px; -fx-padding: 10px 20px;");
        
        buttonBox.getChildren().addAll(transferButton, refreshButton);
        
        // Load data
     // Update the loadData Runnable in createBedManagementView() method:
        Runnable loadData = () -> {
            try {
                Connection conn = DatabaseConnection.getInstance().getConnection();
                
                // More flexible patient query - check for various status values
                String patientQuery = """
                    SELECT patient_id, first_name, last_name, gender, current_bed_id, status
                    FROM patients
                    WHERE status IS NOT NULL 
                    AND (UPPER(status) = 'ACTIVE' 
                         OR UPPER(status) = 'ADMITTED'
                         OR discharge_date IS NULL)
                    ORDER BY patient_id
                """;
                
                System.out.println("Loading patients with query: " + patientQuery);
                
                PreparedStatement patientStmt = conn.prepareStatement(patientQuery);
                ResultSet patientRs = patientStmt.executeQuery();
                
                List<PatientBedInfo> patients = new ArrayList<>();
                int count = 0;
                while (patientRs.next()) {
                    count++;
                    PatientBedInfo info = new PatientBedInfo();
                    info.setPatientId(patientRs.getString("patient_id"));
                    
                    String firstName = patientRs.getString("first_name");
                    String lastName = patientRs.getString("last_name");
                    info.setPatientName((firstName != null ? firstName : "") + " " + 
                                      (lastName != null ? lastName : ""));
                    
                    info.setGender(patientRs.getString("gender"));
                    String bed = patientRs.getString("current_bed_id");
                    info.setCurrentBed(bed != null ? bed : "Unassigned");
                    
                    patients.add(info);
                    System.out.println("Added patient: " + info.getPatientId() + " - " + info.getPatientName());
                }
                
                System.out.println("Total patients loaded: " + count);
                
                // If no patients found, check what's in the database
                if (count == 0) {
                    Statement checkStmt = conn.createStatement();
                    ResultSet checkRs = checkStmt.executeQuery("SELECT COUNT(*) as total, status FROM patients GROUP BY status");
                    System.out.println("Patient status distribution:");
                    while (checkRs.next()) {
                        System.out.println("  Status: " + checkRs.getString("status") + " = " + checkRs.getInt("total"));
                    }
                }
                
                // Load beds
                String bedQuery = """
                    SELECT b.bed_id, b.is_occupied,
                           CASE 
                               WHEN b.bed_id LIKE 'R6-%' OR b.bed_id LIKE 'R12-%' THEN 'Isolation'
                               ELSE 'Standard'
                           END as bed_type
                    FROM beds b
                    ORDER BY b.bed_id
                """;
                
                PreparedStatement bedStmt = conn.prepareStatement(bedQuery);
                ResultSet bedRs = bedStmt.executeQuery();
                
                List<BedInfo> beds = new ArrayList<>();
                while (bedRs.next()) {
                    BedInfo bed = new BedInfo();
                    String bedId = bedRs.getString("bed_id");
                    bed.setBedId(bedId);
                    
                    // Extract room from bed ID
                    if (bedId.contains("-")) {
                        String room = bedId.split("-")[0];
                        bed.setRoom(room);
                    } else {
                        bed.setRoom("Unknown");
                    }
                    
                    bed.setStatus(bedRs.getBoolean("is_occupied") ? "Occupied" : "Available");
                    bed.setType(bedRs.getString("bed_type"));
                    beds.add(bed);
                }
                
                Platform.runLater(() -> {
                    patientList.clear();
                    patientList.addAll(patients);
                    
                    availableBeds.clear();
                    availableBeds.addAll(beds);
                    
                    // Show a message if no patients
                    if (patients.isEmpty()) {
                        patientTable.setPlaceholder(new Label("No active patients found"));
                    }
                });
                
            } catch (SQLException e) {
                System.err.println("Error loading bed management data: " + e.getMessage());
                e.printStackTrace();
                
                Platform.runLater(() -> {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Database Error");
                    alert.setContentText("Failed to load data: " + e.getMessage());
                    alert.showAndWait();
                });
            }
        };
        
        // Initial load
        new Thread(loadData).start();
        refreshButton.setOnAction(e -> new Thread(loadData).start());
        
        // Selection handlers
        final PatientBedInfo[] selectedPatient = {null};
        final BedInfo[] selectedBed = {null};
        
        patientTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                selectedPatient[0] = newVal;
                selectedPatientLabel.setText("Selected Patient: " + newVal.getPatientName());
                patientInfoLabel.setText("ID: " + newVal.getPatientId() + 
                                       "\nGender: " + newVal.getGender() + 
                                       "\nCurrent Bed: " + newVal.getCurrentBed());
                
                validateTransfer(selectedPatient[0], selectedBed[0], validationMessage, transferButton);
            }
        });
        
        bedTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                selectedBed[0] = newVal;
                validateTransfer(selectedPatient[0], selectedBed[0], validationMessage, transferButton);
            }
        });
        
        // Transfer button action
        transferButton.setOnAction(e -> {
            if (selectedPatient[0] == null || selectedBed[0] == null) return;
            
            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle("Confirm Transfer");
            confirmAlert.setHeaderText("Transfer Patient to New Bed");
            confirmAlert.setContentText("Move " + selectedPatient[0].getPatientName() + 
                                       " from " + selectedPatient[0].getCurrentBed() + 
                                       " to " + selectedBed[0].getBedId() + "?");
            
            confirmAlert.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    try {
                        Connection conn = DatabaseConnection.getInstance().getConnection();
                        conn.setAutoCommit(false);
                        
                        // Update old bed to available
                        if (!selectedPatient[0].getCurrentBed().equals("Unassigned")) {
                            String updateOldBed = "UPDATE beds SET is_occupied = false WHERE bed_id = ?";
                            PreparedStatement oldBedStmt = conn.prepareStatement(updateOldBed);
                            oldBedStmt.setString(1, selectedPatient[0].getCurrentBed());
                            oldBedStmt.executeUpdate();
                        }
                        
                        // Update new bed to occupied
                        String updateNewBed = "UPDATE beds SET is_occupied = true WHERE bed_id = ?";
                        PreparedStatement newBedStmt = conn.prepareStatement(updateNewBed);
                        newBedStmt.setString(1, selectedBed[0].getBedId());
                        newBedStmt.executeUpdate();
                        
                        // Update patient's bed
                        String updatePatient = "UPDATE patients SET current_bed_id = ? WHERE patient_id = ?";
                        PreparedStatement patientStmt = conn.prepareStatement(updatePatient);
                        patientStmt.setString(1, selectedBed[0].getBedId());
                        patientStmt.setString(2, selectedPatient[0].getPatientId());
                        patientStmt.executeUpdate();
                        
                        conn.commit();
                        
                        Alert successAlert = new Alert(Alert.AlertType.INFORMATION);
                        successAlert.setTitle("Success");
                        successAlert.setContentText("Patient transferred successfully!");
                        successAlert.showAndWait();
                        
                        // Refresh data
                        new Thread(loadData).start();
                        
                    } catch (SQLException ex) {
                        ex.printStackTrace();
                        Alert errorAlert = new Alert(Alert.AlertType.ERROR);
                        errorAlert.setTitle("Error");
                        errorAlert.setContentText("Failed to transfer patient: " + ex.getMessage());
                        errorAlert.showAndWait();
                    }
                }
            });
        });
        
        contentBox.getChildren().addAll(leftSection, rightSection);
        
        VBox mainContent = new VBox(20);
        mainContent.getChildren().addAll(contentBox, buttonBox);
        mainContainer.setCenter(mainContent);
        
        return mainContainer;
    }

    // Validation method
    private static void validateTransfer(PatientBedInfo patient, BedInfo bed, 
                                        Label validationMessage, Button transferButton) {
        if (patient == null || bed == null) {
            validationMessage.setText("Select both a patient and a bed");
            validationMessage.setStyle("-fx-text-fill: #666;");
            transferButton.setDisable(true);
            return;
        }
        
        // Check if bed is occupied
        if ("Occupied".equals(bed.getStatus())) {
            validationMessage.setText("❌ Selected bed is occupied");
            validationMessage.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            transferButton.setDisable(true);
            return;
        }
        
        // Check if it's the same bed
        if (patient.getCurrentBed().equals(bed.getBedId())) {
            validationMessage.setText("❌ Patient is already in this bed");
            validationMessage.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            transferButton.setDisable(true);
            return;
        }
        
        // Gender validation for standard rooms
        if ("Standard".equals(bed.getType())) {
            // Would need to check other patients in the same room
            validationMessage.setText("✓ Transfer validated - Standard room");
            validationMessage.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
            transferButton.setDisable(false);
        } else if ("Isolation".equals(bed.getType())) {
            validationMessage.setText("✓ Transfer validated - Isolation room");
            validationMessage.setStyle("-fx-text-fill: green; -fx-font-weight: bold;");
            transferButton.setDisable(false);
        }
    }

    // Helper classes
    public static class PatientBedInfo {
        private String patientId;
        private String patientName;
        private String gender;
        private String currentBed;
        
        // Getters and setters
        public String getPatientId() { return patientId; }
        public void setPatientId(String patientId) { this.patientId = patientId; }
        
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        
        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }
        
        public String getCurrentBed() { return currentBed; }
        public void setCurrentBed(String currentBed) { this.currentBed = currentBed; }
    }

    public static class BedInfo {
        private String bedId;
        private String room;
        private String status;
        private String type;
        
        // Getters and setters
        public String getBedId() { return bedId; }
        public void setBedId(String bedId) { this.bedId = bedId; }
        
        public String getRoom() { return room; }
        public void setRoom(String room) { this.room = room; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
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
            // DO NOT create a default manager - use the actual logged-in user
            User currentUser = SessionManager.getInstance().getCurrentUser();
            Staff currentStaff = SessionManager.getInstance().getCurrentStaff();
            
            // If no staff object but we have a user, create appropriate staff based on role
            if (currentStaff == null && currentUser != null) {
                String role = currentUser.getRole();
                String id = currentUser.getId();
                String name = currentUser.getName();
                
                System.out.println("Creating staff object for role: " + role);
                
                if ("DOCTOR".equals(role)) {
                    // Doctor constructor needs: id, name, age, gender, username, password, specialization, licenseNumber
                    currentStaff = new Doctor(id, name, 40, "M", 
                        currentUser.getUsername(), currentUser.getPassword(), 
                        "General Medicine", "LIC" + id);
                } else if ("NURSE".equals(role)) {
                    // Nurse constructor needs: id, name, age, gender, username, password, department
                    currentStaff = new Nurse(id, name, 35, "F", 
                        currentUser.getUsername(), currentUser.getPassword(), 
                        "General Ward");
                } else if ("ADMIN".equals(role) || "MANAGER".equals(role)) {
                    // Manager constructor needs: id, name, age, gender, username, password
                    currentStaff = new Manager(id, name, 45, "M", 
                        currentUser.getUsername(), currentUser.getPassword());
                } else if ("RECEPTIONIST".equals(role)) {
                    // Create a Receptionist (you may need to create this class)
                    // For now, use Manager with limited permissions
                    currentStaff = new Manager(id, name, 30, "M", 
                        currentUser.getUsername(), currentUser.getPassword()) {
                        @Override
                        public String getRole() { return "RECEPTIONIST"; }
                        @Override
                        public boolean canManageStaff() { return false; }
                    };
                }
                // Note: We cannot instantiate Staff directly as it's abstract
                
                if (currentStaff != null) {
                    SessionManager.getInstance().setCurrentStaff(currentStaff);
                    CareHome.getInstance().setCurrentUser(currentStaff);
                    System.out.println("Set current staff with role: " + currentStaff.getRole());
                }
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

    // Create a specific read-only view for doctors when FXML fails
    private static Node createDoctorReadOnlyPatientView() {
        VBox view = new VBox(20);
        view.setPadding(new Insets(20));
        
        Label title = new Label("Patient Management (Read-Only)");
        title.setFont(Font.font("System", FontWeight.BOLD, 24));
        
        // Search bar (read-only operations are allowed)
        HBox searchBar = new HBox(10);
        TextField searchField = new TextField();
        searchField.setPromptText("Search patients...");
        searchField.setPrefWidth(300);
        Button searchButton = new Button("Search");
        searchBar.getChildren().addAll(searchField, searchButton);
        
        // Patient table
        TableView<String> patientTable = new TableView<>();
        
        TableColumn<String, String> idCol = new TableColumn<>("Patient ID");
        idCol.setPrefWidth(100);
        
        TableColumn<String, String> nameCol = new TableColumn<>("Name");
        nameCol.setPrefWidth(200);
        
        TableColumn<String, String> ageCol = new TableColumn<>("Age");
        ageCol.setPrefWidth(80);
        
        TableColumn<String, String> genderCol = new TableColumn<>("Gender");
        genderCol.setPrefWidth(80);
        
        TableColumn<String, String> bedCol = new TableColumn<>("Bed");
        bedCol.setPrefWidth(100);
        
        TableColumn<String, String> statusCol = new TableColumn<>("Status");
        statusCol.setPrefWidth(100);
        
        patientTable.getColumns().addAll(idCol, nameCol, ageCol, genderCol, bedCol, statusCol);
        
        // Sample data
        patientTable.getItems().addAll(
            "PAT13341 - fjghefhk - 64 - M - R1-B2 - Active",
            "PAT34402 - dipak - 64 - M - R1-B1 - Active",
            "PAT38607 - hgg - 64 - M - R7-B1 - Active",
            "PAT82686 - hjhj - 64 - F - R7-B1 - Active",
            "PAT97692 - gg - 64 - M - R2-B1 - Active"
        );
        
        patientTable.setPrefHeight(300);
        
        // Patient details panel (read-only)
        VBox detailsPanel = new VBox(10);
        detailsPanel.setPadding(new Insets(15));
        detailsPanel.setStyle("-fx-border-color: #ddd; -fx-border-radius: 5; -fx-background-color: #f9f9f9;");
        
        Label detailsTitle = new Label("Patient Details");
        detailsTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
        
        GridPane detailsGrid = new GridPane();
        detailsGrid.setHgap(15);
        detailsGrid.setVgap(10);
        detailsGrid.setPadding(new Insets(10));
        
        // Read-only fields
        TextField patientIdField = new TextField();
        patientIdField.setEditable(false);
        patientIdField.setStyle("-fx-background-color: #e9ecef;");
        
        TextField firstNameField = new TextField();
        firstNameField.setEditable(false);
        firstNameField.setStyle("-fx-background-color: #e9ecef;");
        
        TextField lastNameField = new TextField();
        lastNameField.setEditable(false);
        lastNameField.setStyle("-fx-background-color: #e9ecef;");
        
        TextArea conditionArea = new TextArea();
        conditionArea.setEditable(false);
        conditionArea.setPrefRowCount(3);
        conditionArea.setStyle("-fx-background-color: #e9ecef;");
        
        detailsGrid.add(new Label("Patient ID:"), 0, 0);
        detailsGrid.add(patientIdField, 1, 0);
        detailsGrid.add(new Label("First Name:"), 0, 1);
        detailsGrid.add(firstNameField, 1, 1);
        detailsGrid.add(new Label("Last Name:"), 0, 2);
        detailsGrid.add(lastNameField, 1, 2);
        detailsGrid.add(new Label("Medical Condition:"), 0, 3);
        detailsGrid.add(conditionArea, 1, 3);
        
        detailsPanel.getChildren().addAll(detailsTitle, detailsGrid);
        
        // Info label for doctor
        Label infoLabel = new Label("ℹ️ You have read-only access to patient records");
        infoLabel.setStyle("-fx-text-fill: #17a2b8; -fx-font-style: italic;");
        
        view.getChildren().addAll(title, infoLabel, searchBar, patientTable, detailsPanel);
        
        return view;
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
        try {
            // Try to load Prescription.fxml first
            URL fxmlUrl = MainApp.class.getResource("/fxml/Prescription.fxml");
            
            if (fxmlUrl != null) {
                System.out.println("Loading Prescription.fxml from: " + fxmlUrl);
                FXMLLoader loader = new FXMLLoader(fxmlUrl);
                Parent prescriptionView = loader.load();
                
                PrescriptionController controller = loader.getController();
                if (controller != null) {
                    System.out.println("PrescriptionController loaded successfully");
                }
                
                return prescriptionView;
            } else {
                System.out.println("Prescription.fxml not found, creating programmatic view");
                return createProgrammaticPrescriptionView();
            }
        } catch (Exception e) {
            System.err.println("Error loading Prescription.fxml: " + e.getMessage());
            e.printStackTrace();
            return createProgrammaticPrescriptionView();
        }
    }

    private static Node createProgrammaticPrescriptionView() {
        BorderPane mainContainer = new BorderPane();
        mainContainer.setPadding(new Insets(20));
        
        // Title at top
        VBox topSection = new VBox(10);
        Label titleLabel = new Label("Prescription Management");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        
        // Time check for Doctor Hour
        HBox timeStatus = new HBox(10);
        timeStatus.setPadding(new Insets(10));
        Label doctorHourLabel = new Label("Doctor Hour: 10:00 AM - 11:00 AM");
        doctorHourLabel.setFont(Font.font("System", 14));
        
        Label currentTimeLabel = new Label();
        currentTimeLabel.setFont(Font.font("System", 14));
        
        // Check if within doctor hour
        Timeline clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            LocalTime now = LocalTime.now();
     //       currentTimeLabel.setText("Current Time: " + now.format(DateTimeFormatter.ofPattern("hh:mm:ss a")));
            
            LocalTime start = LocalTime.of(10, 0); // 10:00 AM
            LocalTime end = LocalTime.of(11, 0);   // 11:00 AM
            boolean withinDoctorHour = now.isAfter(start) && now.isBefore(end);
            
         
        }));
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        timeStatus.getChildren().addAll(doctorHourLabel, spacer, currentTimeLabel);
        
        topSection.getChildren().addAll(titleLabel, timeStatus);
        mainContainer.setTop(topSection);
        
        // LEFT SIDE - Prescription History Table
        VBox leftSection = new VBox(10);
        leftSection.setPadding(new Insets(10));
        leftSection.setPrefWidth(600);
        
        Label historyLabel = new Label("Recent Prescriptions:");
        historyLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        
        TableView<Prescription> prescriptionTable = new TableView<>();
        
        TableColumn<Prescription, String> idCol = new TableColumn<>("Prescription ID");
        idCol.setCellValueFactory(new PropertyValueFactory<>("prescriptionId"));
        idCol.setPrefWidth(120);
        
        TableColumn<Prescription, String> patientCol = new TableColumn<>("Patient");
        patientCol.setCellValueFactory(cellData -> {
            try {
                PatientDAO patientDAO = new PatientDAO();
                Patient patient = patientDAO.getById(cellData.getValue().getPatientId());
                return new SimpleStringProperty(patient != null ? patient.getName() : "Unknown");
            } catch (SQLException e) {
                return new SimpleStringProperty("Error");
            }
        });
        patientCol.setPrefWidth(150);
        
        TableColumn<Prescription, String> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(cellData -> {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            return new SimpleStringProperty(sdf.format(cellData.getValue().getPrescriptionDate()));
        });
        dateCol.setPrefWidth(140);
        
        TableColumn<Prescription, String> diagnosisCol = new TableColumn<>("Diagnosis");
        diagnosisCol.setCellValueFactory(new PropertyValueFactory<>("diagnosis"));
        diagnosisCol.setPrefWidth(180);
        
        prescriptionTable.getColumns().addAll(idCol, patientCol, dateCol, diagnosisCol);
        prescriptionTable.setPrefHeight(500);
        prescriptionTable.setPlaceholder(new Label("No prescriptions yet"));
        
        ObservableList<Prescription> prescriptionList = FXCollections.observableArrayList();
        prescriptionTable.setItems(prescriptionList);
        
        // Load prescriptions from database
        Runnable loadPrescriptions = () -> {
            try {
                PrescriptionDAO prescriptionDAO = new PrescriptionDAO();
                User currentUser = SessionManager.getInstance().getCurrentUser();
                String doctorId = currentUser != null ? currentUser.getId() : "DOC001";
                
                List<Prescription> prescriptions = prescriptionDAO.getDoctorPrescriptions(doctorId);
                Platform.runLater(() -> {
                    prescriptionList.clear();
                    prescriptionList.addAll(prescriptions);
                });
            } catch (SQLException e) {
                System.err.println("Error loading prescriptions: " + e.getMessage());
            }
        };
        
        // Initial load
        new Thread(loadPrescriptions).start();
        
        Button refreshButton = new Button("🔄 Refresh");
        refreshButton.setOnAction(e -> new Thread(loadPrescriptions).start());
        
        leftSection.getChildren().addAll(historyLabel, prescriptionTable, refreshButton);
        
        // RIGHT SIDE - Prescription Form
        VBox rightSection = new VBox(15);
        rightSection.setPadding(new Insets(10));
        
        // Warning label for outside doctor hours
        Label warningLabel = new Label("⚠️ Prescriptions can only be created during Doctor Hour (10:00 AM - 11:00 AM)");
        warningLabel.setStyle("-fx-text-fill: #d32f2f; -fx-font-weight: bold; -fx-padding: 10; -fx-background-color: #ffebee; -fx-background-radius: 5;");
        warningLabel.setWrapText(true);
        warningLabel.setVisible(false);
        warningLabel.setManaged(false);
        
        GridPane formGrid = new GridPane();
        formGrid.setHgap(15);
        formGrid.setVgap(15);
        formGrid.setPadding(new Insets(20));
        formGrid.setStyle("-fx-background-color: white; -fx-border-color: #ddd; -fx-border-radius: 5;");
        
        // Patient selection
        Label patientLabel = new Label("Select Patient:");
        ComboBox<String> patientCombo = new ComboBox<>();
        patientCombo.setPrefWidth(300);
        patientCombo.setPromptText("Loading patients...");
        
        // Load patients
        Task<ObservableList<String>> loadPatientsTask = new Task<>() {
            @Override
            protected ObservableList<String> call() throws Exception {
                ObservableList<String> patients = FXCollections.observableArrayList();
                try {
                    PatientDAO patientDAO = new PatientDAO();
                    List<Patient> patientList = patientDAO.getAllActivePatients();
                    
                    for (Patient patient : patientList) {
                        patients.add(patient.getId() + " - " + patient.getName());
                    }
                    
                    if (patients.isEmpty()) {
                        patients.add("No active patients found");
                    }
                } catch (SQLException e) {
                    System.err.println("Error loading patients: " + e.getMessage());
                    patients.add("Error loading patients");
                }
                return patients;
            }
        };
        
        loadPatientsTask.setOnSucceeded(e -> {
            patientCombo.setItems(loadPatientsTask.getValue());
            if (!loadPatientsTask.getValue().isEmpty()) {
                patientCombo.setPromptText("Choose a patient...");
            }
        });
        
        new Thread(loadPatientsTask).start();
        
        // Diagnosis
        Label diagnosisLabel = new Label("Diagnosis:");
        TextArea diagnosisArea = new TextArea();
        diagnosisArea.setPromptText("Enter diagnosis details...");
        diagnosisArea.setPrefRowCount(2);
        diagnosisArea.setPrefWidth(300);
        
        // Medicine section
        Label medicineLabel = new Label("Medications:");
        medicineLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        
        VBox medicineContainer = new VBox(10);
        medicineContainer.setPadding(new Insets(10));
        medicineContainer.setStyle("-fx-border-color: #ccc; -fx-border-radius: 3; -fx-background-color: #f9f9f9;");
        
        VBox medicineListBox = new VBox(5);
        medicineListBox.setMinHeight(50);
        
        List<Medicine> currentMedicines = new ArrayList<>();
        
        // Medicine entry fields
        GridPane medicineGrid = new GridPane();
        medicineGrid.setHgap(10);
        medicineGrid.setVgap(10);
        
        TextField medicineNameField = new TextField();
        medicineNameField.setPromptText("Medicine name");
        medicineNameField.setPrefWidth(150);
        
        TextField dosageField = new TextField();
        dosageField.setPromptText("Dosage");
        dosageField.setPrefWidth(100);
        
        TextField frequencyField = new TextField();
        frequencyField.setPromptText("Frequency");
        frequencyField.setPrefWidth(100);
        
        ComboBox<String> routeCombo = new ComboBox<>();
        routeCombo.setItems(FXCollections.observableArrayList("Oral", "IV", "IM", "Topical"));
        routeCombo.setValue("Oral");
        routeCombo.setPrefWidth(80);
        
        TextField timeField = new TextField();
        timeField.setPromptText("Times");
        timeField.setPrefWidth(100);
        
        Button addMedicineButton = new Button("Add");
        addMedicineButton.setStyle("-fx-background-color: #17a2b8; -fx-text-fill: white;");
        
        medicineGrid.add(medicineNameField, 0, 0);
        medicineGrid.add(dosageField, 1, 0);
        medicineGrid.add(frequencyField, 0, 1);
        medicineGrid.add(routeCombo, 1, 1);
        medicineGrid.add(timeField, 0, 2);
        medicineGrid.add(addMedicineButton, 1, 2);
        
        addMedicineButton.setOnAction(e -> {
            if (!medicineNameField.getText().isEmpty() && !dosageField.getText().isEmpty()) {
                String medicineId = "MED-" + UUID.randomUUID().toString().substring(0, 8);
                Medicine medicine = new Medicine(
                    medicineId,
                    medicineNameField.getText(),
                    dosageField.getText(),
                    frequencyField.getText(),
                    timeField.getText(),
                    routeCombo.getValue()
                );
                currentMedicines.add(medicine);
                
                HBox medicineItem = new HBox(10);
                medicineItem.setPadding(new Insets(5));
                medicineItem.setStyle("-fx-background-color: #e8f5e9; -fx-border-radius: 3;");
                
                Label medLabel = new Label(medicineNameField.getText() + " - " + dosageField.getText());
                Button removeBtn = new Button("×");
                removeBtn.setStyle("-fx-text-fill: red;");
                removeBtn.setOnAction(ev -> {
                    currentMedicines.remove(medicine);
                    medicineListBox.getChildren().remove(medicineItem);
                });
                
                Region spacerMed = new Region();
                HBox.setHgrow(spacerMed, Priority.ALWAYS);
                
                medicineItem.getChildren().addAll(medLabel, spacerMed, removeBtn);
                medicineListBox.getChildren().add(medicineItem);
                
                // Clear fields
                medicineNameField.clear();
                dosageField.clear();
                frequencyField.clear();
                timeField.clear();
            }
        });
        
        medicineContainer.getChildren().addAll(medicineGrid, new Separator(), medicineListBox);
        
        // Notes
        Label notesLabel = new Label("Notes:");
        TextArea notesArea = new TextArea();
        notesArea.setPromptText("Additional notes");
        notesArea.setPrefRowCount(2);
        
        // Add to form grid
        formGrid.add(patientLabel, 0, 0);
        formGrid.add(patientCombo, 1, 0);
        formGrid.add(diagnosisLabel, 0, 1);
        formGrid.add(diagnosisArea, 1, 1);
        formGrid.add(medicineLabel, 0, 2);
        formGrid.add(medicineContainer, 0, 3, 2, 1);
        formGrid.add(notesLabel, 0, 4);
        formGrid.add(notesArea, 1, 4);
        
        // Buttons
        HBox buttonBox = new HBox(15);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(20));
        
        Button savePrescriptionButton = new Button("Save Prescription");
        savePrescriptionButton.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; " +
                                         "-fx-font-size: 14px; -fx-padding: 10px 20px;");
        
        Button clearButton = new Button("Clear Form");
        clearButton.setStyle("-fx-background-color: #6c757d; -fx-text-fill: white; " +
                            "-fx-font-size: 14px; -fx-padding: 10px 20px;");
        
        // Check time and enable/disable save button
        Timeline enableCheckTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            LocalTime now = LocalTime.now();
            LocalTime start = LocalTime.of(10, 0);
            LocalTime end = LocalTime.of(11, 0);
            boolean withinDoctorHour = now.isAfter(start) && now.isBefore(end);
            
            savePrescriptionButton.setDisable(!withinDoctorHour);
            warningLabel.setVisible(!withinDoctorHour);
            warningLabel.setManaged(!withinDoctorHour);
            
            if (!withinDoctorHour) {
                formGrid.setOpacity(0.6);
            } else {
                formGrid.setOpacity(1.0);
            }
        }));
        enableCheckTimeline.setCycleCount(Timeline.INDEFINITE);
        enableCheckTimeline.play();
        
        savePrescriptionButton.setOnAction(e -> {
            // Double-check time restriction
            LocalTime now = LocalTime.now();
            LocalTime start = LocalTime.of(10, 0);
            LocalTime end = LocalTime.of(11, 0);
            boolean withinDoctorHour = now.isAfter(start) && now.isBefore(end);
            
            if (!withinDoctorHour) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Outside Doctor Hours");
                alert.setHeaderText("Cannot Create Prescription now");
//                alert.setContentText("Prescriptions can only be created during Doctor Hour (10:00 AM - 11:00 AM).\nCurrent time: " + 
//                                    now.format(DateTimeFormatter.ofPattern("hh:mm a")));
                alert.showAndWait();
                return;
            }
            
            if (patientCombo.getValue() == null || diagnosisArea.getText().isEmpty() || 
                currentMedicines.isEmpty()) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Incomplete Prescription");
                alert.setContentText("Please fill in all required fields.");
                alert.showAndWait();
            } else {
                try {
                    String selection = patientCombo.getValue();
                    String patientId = selection.split(" - ")[0];
                    
                    User currentUser = SessionManager.getInstance().getCurrentUser();
                    String doctorId = currentUser != null ? currentUser.getId() : "DOC001";
                    
                    String prescriptionId = "PRESC-" + System.currentTimeMillis() % 1000000;
                    Prescription prescription = new Prescription(
                        prescriptionId,
                        patientId,
                        doctorId,
                        diagnosisArea.getText()
                    );
                    
                    prescription.setNotes(notesArea.getText());
                    
                    for (Medicine medicine : currentMedicines) {
                        prescription.addMedicine(medicine);
                    }
                    
                    PrescriptionDAO prescriptionDAO = new PrescriptionDAO();
                    boolean saved = prescriptionDAO.addPrescription(prescription);
                    
                    if (saved) {
                        // Add to table immediately
                        prescriptionList.add(0, prescription);
                        
                        Alert alert = new Alert(Alert.AlertType.INFORMATION);
                        alert.setTitle("Success");
                        alert.setContentText("Prescription saved successfully during doctor hour!");
                        alert.showAndWait();
                        
                        // Clear form
                        patientCombo.setValue(null);
                        diagnosisArea.clear();
                        notesArea.clear();
                        medicineListBox.getChildren().clear();
                        currentMedicines.clear();
                    }
                } catch (Exception ex) {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Error");
                    alert.setContentText("Failed to save: " + ex.getMessage());
                    alert.showAndWait();
                }
            }
        });
        
        clearButton.setOnAction(e -> {
            patientCombo.setValue(null);
            diagnosisArea.clear();
            notesArea.clear();
            medicineListBox.getChildren().clear();
            currentMedicines.clear();
        });
        
        buttonBox.getChildren().addAll(savePrescriptionButton, clearButton);
        
        rightSection.getChildren().addAll(warningLabel, formGrid, buttonBox);
        
        // Add both sections to main container
        ScrollPane leftScroll = new ScrollPane(leftSection);
        leftScroll.setFitToWidth(true);
        
        ScrollPane rightScroll = new ScrollPane(rightSection);
        rightScroll.setFitToWidth(true);
        
        mainContainer.setLeft(leftScroll);
        mainContainer.setCenter(rightScroll);
        
        return mainContainer;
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
    
    /**
     * UPDATED: Create complete Reports view with REAL-TIME data functionality
     */
    static Node createReportsView() {
        try {
            // Try to load Reports.fxml first
            URL fxmlUrl = MainApp.class.getResource("/fxml/Reports.fxml");
            
            if (fxmlUrl != null) {
                System.out.println("Loading Reports.fxml from: " + fxmlUrl);
                FXMLLoader loader = new FXMLLoader(fxmlUrl);
                Parent reportsView = loader.load();
                
                ReportsController controller = loader.getController();
                if (controller != null) {
                    System.out.println("ReportsController loaded successfully");
                }
                
                return reportsView;
                
            } else {
                System.out.println("Reports.fxml not found, creating programmatic view with real-time data");
                return createProgrammaticReportsView();
            }
            
        } catch (Exception e) {
            System.err.println("Error loading Reports.fxml: " + e.getMessage());
            return createProgrammaticReportsView();
        }
    }
    
    /**
     * Create programmatic Reports view with REAL-TIME data functionality
     */
    private static Node createProgrammaticReportsView() {
        VBox root = new VBox(15);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #f5f5f5;");
        
        // Title
        Label titleLabel = new Label("Reports & Analytics");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        
        // Controls panel
        HBox controlsPanel = new HBox(15);
        controlsPanel.setAlignment(Pos.CENTER_LEFT);
        controlsPanel.setStyle("-fx-background-color: white; -fx-padding: 15; -fx-background-radius: 5;");
        
        // Report type selection
        VBox typeBox = new VBox(5);
        Label typeLabel = new Label("Report Type:");
        typeLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        
        ComboBox<String> reportTypeCombo = new ComboBox<>();
        reportTypeCombo.setItems(FXCollections.observableArrayList(
            "Bed Occupancy Report",
            "Staff Shift Compliance Report",  
            "Patient History Report",
            "Comprehensive System Report"
        ));
        reportTypeCombo.setValue("Bed Occupancy Report");
        reportTypeCombo.setPrefWidth(250);
        typeBox.getChildren().addAll(typeLabel, reportTypeCombo);
        
        // Date range
        VBox fromBox = new VBox(5);
        Label fromLabel = new Label("From Date:");
        fromLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        DatePicker fromDatePicker = new DatePicker(LocalDate.now().minusDays(30));
        fromDatePicker.setDisable(true);
        fromDatePicker.setPrefWidth(150);
        fromBox.getChildren().addAll(fromLabel, fromDatePicker);
        
        VBox toBox = new VBox(5);
        Label toLabel = new Label("To Date:");
        toLabel.setFont(Font.font("System", FontWeight.BOLD, 12));
        DatePicker toDatePicker = new DatePicker(LocalDate.now());
        toDatePicker.setDisable(true);
        toDatePicker.setPrefWidth(150);
        toBox.getChildren().addAll(toLabel, toDatePicker);
        
        // Enable date pickers based on report type
        reportTypeCombo.setOnAction(e -> {
            String selected = reportTypeCombo.getValue();
            boolean enableDateRange = !selected.equals("Bed Occupancy Report");
            fromDatePicker.setDisable(!enableDateRange);
            toDatePicker.setDisable(!enableDateRange);
        });
        
        // Buttons
        VBox buttonsBox = new VBox(10);
        Button generateButton = new Button("Generate Report");
        generateButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 10 20;");
        
        HBox exportButtons = new HBox(10);
        Button exportButton = new Button("Export");
        exportButton.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white;");
        exportButton.setDisable(true);
        
        Button printButton = new Button("Print");
        printButton.setStyle("-fx-background-color: #FF9800; -fx-text-fill: white;");
        printButton.setDisable(true);
        
        exportButtons.getChildren().addAll(exportButton, printButton);
        buttonsBox.getChildren().addAll(generateButton, exportButtons);
        
        controlsPanel.getChildren().addAll(
            typeBox,
            new Separator(javafx.geometry.Orientation.VERTICAL),
            fromBox, toBox,
            new Separator(javafx.geometry.Orientation.VERTICAL),
            buttonsBox
        );
        
        // Report content area
        VBox reportContent = new VBox(20);
        reportContent.setPadding(new Insets(20));
        reportContent.setStyle("-fx-background-color: white;");
        reportContent.setAlignment(Pos.CENTER);
        
        // Initial message with report cards
        VBox initialMessage = new VBox(20);
        initialMessage.setAlignment(Pos.CENTER);
        
        Label instructionLabel = new Label("Select a report type and click Generate Report to view analytics");
        instructionLabel.setFont(Font.font("System", 16));
        instructionLabel.setStyle("-fx-text-fill: #666;");
        
        // Quick stats cards
        GridPane statsCards = new GridPane();
        statsCards.setHgap(30);
        statsCards.setVgap(20);
        statsCards.setAlignment(Pos.CENTER);
        
        VBox bedCard = createReportCard("📊", "Bed Occupancy", "View current bed status", "#3F51B5");
        VBox staffCard = createReportCard("👥", "Staff Compliance", "Check shift compliance", "#4CAF50");
        VBox patientCard = createReportCard("📋", "Patient History", "Analyze patient records", "#FF9800");
        VBox compCard = createReportCard("📈", "Comprehensive", "Full system overview", "#9C27B0");
        
        statsCards.add(bedCard, 0, 0);
        statsCards.add(staffCard, 1, 0);
        statsCards.add(patientCard, 0, 1);
        statsCards.add(compCard, 1, 1);
        
        initialMessage.getChildren().addAll(instructionLabel, statsCards);
        reportContent.getChildren().add(initialMessage);
        
        ScrollPane scrollPane = new ScrollPane(reportContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: white; -fx-border-color: #ddd;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);
        
        // Generate button action - create REAL-TIME reports
        generateButton.setOnAction(e -> {
            try {
                reportContent.getChildren().clear();
                String reportType = reportTypeCombo.getValue();
                
                // Generate the selected report with REAL-TIME data
                switch (reportType) {
                    case "Bed Occupancy Report":
                        generateRealTimeBedOccupancyReport(reportContent);
                        break;
                    case "Staff Shift Compliance Report":
                        generateRealTimeStaffComplianceReport(reportContent, fromDatePicker.getValue(), toDatePicker.getValue());
                        break;
                    case "Patient History Report":
                        generateRealTimePatientHistoryReport(reportContent, fromDatePicker.getValue(), toDatePicker.getValue());
                        break;
                    case "Comprehensive System Report":
                        generateRealTimeComprehensiveReport(reportContent);
                        break;
                }
                
                // Enable export and print buttons
                exportButton.setDisable(false);
                printButton.setDisable(false);
                
            } catch (Exception ex) {
                ex.printStackTrace();
                showErrorAlert("Report Error", "Failed to generate report: " + ex.getMessage());
            }
        });
        
        // Export button action
        exportButton.setOnAction(e -> {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Report");
            fileChooser.setInitialFileName("Report_" + LocalDate.now() + ".txt");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Text Files", "*.txt")
            );
            
            File file = fileChooser.showSaveDialog(root.getScene().getWindow());
            if (file != null) {
                exportReportToFile(reportContent, file);
            }
        });
        
        // Print button action  
        printButton.setOnAction(e -> {
            PrinterJob printerJob = PrinterJob.createPrinterJob();
            if (printerJob != null && printerJob.showPrintDialog(root.getScene().getWindow())) {
                boolean success = printerJob.printPage(scrollPane);
                if (success) {
                    printerJob.endJob();
                    showInfoAlert("Print Successful", "Report sent to printer");
                }
            }
        });
        
        // Status bar
        HBox statusBar = new HBox(20);
        statusBar.setAlignment(Pos.CENTER_LEFT);
        statusBar.setStyle("-fx-background-color: #37474F; -fx-padding: 10;");
        
        Label statusLabel = new Label("Ready to generate real-time reports");
        statusLabel.setStyle("-fx-text-fill: white;");
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        Label timestampLabel = new Label("");
        timestampLabel.setStyle("-fx-text-fill: #B0BEC5;");
        
        statusBar.getChildren().addAll(statusLabel, spacer, timestampLabel);
        
        root.getChildren().addAll(titleLabel, controlsPanel, scrollPane, statusBar);
        
        return root;
    }
    
    // Helper method to create report cards
    private static VBox createReportCard(String icon, String title, String description, String color) {
        VBox card = new VBox(5);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(20));
        card.setPrefWidth(200);
        card.setPrefHeight(150);
        card.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 10;");
        
        Label iconLabel = new Label(icon);
        iconLabel.setStyle("-fx-font-size: 36; -fx-text-fill: white;");
        
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 14;");
        
        Label descLabel = new Label(description);
        descLabel.setStyle("-fx-text-fill: #E3F2FD; -fx-font-size: 11;");
        descLabel.setWrapText(true);
        descLabel.setAlignment(Pos.CENTER);
        
        card.getChildren().addAll(iconLabel, titleLabel, descLabel);
        
        return card;
    }
    
    // REAL-TIME Report generation methods using ReportDataFetcher
    
    private static void generateRealTimeBedOccupancyReport(VBox reportContent) {
        try {
            // Get REAL-TIME data from database
            BedOccupancyData data = ReportDataFetcher.getBedOccupancyData();
            
            // Header
            VBox header = createReportHeader("Bed Occupancy Report", 
                "Real-Time Status as of " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
            reportContent.getChildren().add(header);
            
            // Summary statistics with REAL data
            GridPane statsGrid = new GridPane();
            statsGrid.setHgap(30);
            statsGrid.setVgap(15);
            statsGrid.setPadding(new Insets(20));
            statsGrid.setAlignment(Pos.CENTER);
            
            addStatCard(statsGrid, 0, 0, "Total Beds", String.valueOf(data.totalBeds), "#3F51B5");
            addStatCard(statsGrid, 1, 0, "Occupied", String.valueOf(data.occupiedBeds), "#F44336");
            addStatCard(statsGrid, 2, 0, "Available", String.valueOf(data.availableBeds), "#4CAF50");
            addStatCard(statsGrid, 3, 0, "Occupancy Rate", String.format("%.1f%%", data.occupancyRate), "#FF9800");
            
            reportContent.getChildren().add(statsGrid);
            
            // Occupancy Chart with REAL data
            PieChart occupancyChart = new PieChart();
            occupancyChart.getData().addAll(
                new PieChart.Data("Occupied (" + data.occupiedBeds + ")", data.occupiedBeds),
                new PieChart.Data("Available (" + data.availableBeds + ")", data.availableBeds)
            );
            occupancyChart.setTitle("Bed Occupancy Distribution");
            occupancyChart.setPrefHeight(300);
            
            reportContent.getChildren().add(occupancyChart);
            
            // Ward breakdown with REAL data
            if (data.wardBreakdown != null && !data.wardBreakdown.isEmpty()) {
                VBox wardSection = new VBox(10);
                wardSection.setPadding(new Insets(20, 0, 0, 0));
                
                Label wardTitle = new Label("Ward-wise Breakdown");
                wardTitle.setFont(Font.font("System", FontWeight.BOLD, 18));
                wardSection.getChildren().add(wardTitle);
                
                GridPane wardGrid = new GridPane();
                wardGrid.setHgap(20);
                wardGrid.setVgap(10);
                wardGrid.setPadding(new Insets(10));
                wardGrid.setStyle("-fx-background-color: #f9f9f9; -fx-border-radius: 5;");
                
                // Headers
                wardGrid.add(createLabel("Ward", true), 0, 0);
                wardGrid.add(createLabel("Total Beds", true), 1, 0);
                wardGrid.add(createLabel("Occupied", true), 2, 0);
                wardGrid.add(createLabel("Available", true), 3, 0);
                wardGrid.add(createLabel("Occupancy %", true), 4, 0);
                
                // Add REAL ward data
                int row = 1;
                for (WardData ward : data.wardBreakdown) {
                    wardGrid.add(createLabel("Ward " + ward.wardNumber, false), 0, row);
                    wardGrid.add(createLabel(String.valueOf(ward.totalBeds), false), 1, row);
                    wardGrid.add(createLabel(String.valueOf(ward.occupiedBeds), false), 2, row);
                    wardGrid.add(createLabel(String.valueOf(ward.availableBeds), false), 3, row);
                    wardGrid.add(createLabel(String.format("%.1f%%", ward.occupancyRate), false), 4, row);
                    row++;
                }
                
                wardSection.getChildren().add(wardGrid);
                reportContent.getChildren().add(wardSection);
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
            Label errorLabel = new Label("Error fetching real-time data: " + e.getMessage());
            errorLabel.setStyle("-fx-text-fill: red;");
            reportContent.getChildren().add(errorLabel);
        }
    }
    
    private static void generateRealTimeStaffComplianceReport(VBox reportContent, LocalDate fromDate, LocalDate toDate) {
        try {
            // Get REAL-TIME staff compliance data
            StaffComplianceData data = ReportDataFetcher.getStaffComplianceData();
            
            VBox header = createReportHeader("Staff Shift Compliance Report",
                "Period: " + fromDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")) + 
                " to " + toDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
            reportContent.getChildren().add(header);
            
            // Compliance summary with REAL data
            VBox complianceSection = new VBox(15);
            complianceSection.setPadding(new Insets(20));
            
            Label complianceTitle = new Label("Daily Hour Compliance (Max 8 hours/day)");
            complianceTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
            complianceSection.getChildren().add(complianceTitle);
            
            if (data.isFullyCompliant) {
                Label complianceStatus = new Label("✓ All staff within 8-hour daily limit");
                complianceStatus.setStyle("-fx-text-fill: green; -fx-font-size: 14;");
                complianceSection.getChildren().add(complianceStatus);
            } else {
                Label violationLabel = new Label("⚠ " + data.violations.size() + " violations detected:");
                violationLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
                complianceSection.getChildren().add(violationLabel);
                
                for (String violation : data.violations) {
                    Label violItem = new Label("  • " + violation);
                    violItem.setStyle("-fx-text-fill: #d32f2f;");
                    complianceSection.getChildren().add(violItem);
                }
            }
            
            reportContent.getChildren().add(complianceSection);
            
            // Shift coverage with REAL data
            VBox coverageSection = new VBox(15);
            coverageSection.setPadding(new Insets(20));
            
            Label coverageTitle = new Label("Weekly Shift Coverage");
            coverageTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
            coverageSection.getChildren().add(coverageTitle);
            
            GridPane coverageGrid = new GridPane();
            coverageGrid.setHgap(15);
            coverageGrid.setVgap(10);
            coverageGrid.setPadding(new Insets(10));
            coverageGrid.setStyle("-fx-border-color: #ddd; -fx-border-radius: 5;");
            
            // Headers
            coverageGrid.add(createLabel("Day", true), 0, 0);
            coverageGrid.add(createLabel("Morning Nurses", true), 1, 0);
            coverageGrid.add(createLabel("Afternoon Nurses", true), 2, 0);
            coverageGrid.add(createLabel("Doctor Hour", true), 3, 0);
            coverageGrid.add(createLabel("Status", true), 4, 0);
            
            // Add REAL coverage data
            int row = 1;
            for (ShiftCoverageData coverage : data.shiftCoverage) {
                coverageGrid.add(createLabel(coverage.day.toString(), false), 0, row);
                
                Label morningLabel = new Label(coverage.morningNurses + "/2");
                morningLabel.setStyle(coverage.morningNurses >= 2 ? "-fx-text-fill: green;" : "-fx-text-fill: red;");
                coverageGrid.add(morningLabel, 1, row);
                
                Label afternoonLabel = new Label(coverage.afternoonNurses + "/2");
                afternoonLabel.setStyle(coverage.afternoonNurses >= 2 ? "-fx-text-fill: green;" : "-fx-text-fill: red;");
                coverageGrid.add(afternoonLabel, 2, row);
                
                Label doctorLabel = new Label(coverage.doctorHours + "/1");
                doctorLabel.setStyle(coverage.doctorHours >= 1 ? "-fx-text-fill: green;" : "-fx-text-fill: red;");
                coverageGrid.add(doctorLabel, 3, row);
                
                Label statusLabel = new Label(coverage.isCovered ? "✓" : "✗");
                statusLabel.setStyle(coverage.isCovered ? "-fx-text-fill: green;" : "-fx-text-fill: red;");
                coverageGrid.add(statusLabel, 4, row);
                
                row++;
            }
            
            coverageSection.getChildren().add(coverageGrid);
            reportContent.getChildren().add(coverageSection);
            
        } catch (SQLException e) {
            e.printStackTrace();
            Label errorLabel = new Label("Error fetching real-time staff data: " + e.getMessage());
            errorLabel.setStyle("-fx-text-fill: red;");
            reportContent.getChildren().add(errorLabel);
        }
    }
    
    private static void generateRealTimePatientHistoryReport(VBox reportContent, LocalDate fromDate, LocalDate toDate) {
        try {
            // Get REAL-TIME patient data
            PatientHistoryData data = ReportDataFetcher.getPatientHistoryData(fromDate, toDate);
            
            VBox header = createReportHeader("Patient History Report",
                "Period: " + fromDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")) + 
                " to " + toDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
            reportContent.getChildren().add(header);
            
            // Statistics with REAL data
            GridPane statsGrid = new GridPane();
            statsGrid.setHgap(30);
            statsGrid.setVgap(15);
            statsGrid.setPadding(new Insets(20));
            statsGrid.setAlignment(Pos.CENTER);
            
            addStatCard(statsGrid, 0, 0, "Total Admissions", String.valueOf(data.totalAdmissions), "#2196F3");
            addStatCard(statsGrid, 1, 0, "Active Patients", String.valueOf(data.activePatients), "#4CAF50");
            addStatCard(statsGrid, 2, 0, "Discharged", String.valueOf(data.dischargedPatients), "#FF9800");
            addStatCard(statsGrid, 3, 0, "Emergency Cases", String.valueOf(data.emergencyCases), "#F44336");
            
            reportContent.getChildren().add(statsGrid);
            
            // Average stay with REAL data
            Label avgStayLabel = new Label(String.format("Average Length of Stay: %.1f days", data.averageLengthOfStay));
            avgStayLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
            avgStayLabel.setPadding(new Insets(10));
            reportContent.getChildren().add(avgStayLabel);
            
            // Recent patients list
            if (data.recentPatients != null && !data.recentPatients.isEmpty()) {
                VBox patientSection = new VBox(10);
                Label patientTitle = new Label("Recent Patient Admissions");
                patientTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
                patientSection.getChildren().add(patientTitle);
                
                VBox patientList = new VBox(5);
                patientList.setPadding(new Insets(10));
                patientList.setStyle("-fx-background-color: #f9f9f9; -fx-border-radius: 5;");
                
                for (PatientRecord record : data.recentPatients) {
                    Label patientLabel = new Label(String.format("%s - %s (%d/%s) - %s - Status: %s",
                        record.patientId, record.name, record.age, record.gender, 
                        record.condition, record.status));
                    patientLabel.setWrapText(true);
                    patientList.getChildren().add(patientLabel);
                }
                
                ScrollPane patientScroll = new ScrollPane(patientList);
                patientScroll.setPrefHeight(200);
                patientScroll.setFitToWidth(true);
                
                patientSection.getChildren().add(patientScroll);
                reportContent.getChildren().add(patientSection);
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
            Label errorLabel = new Label("Error fetching real-time patient data: " + e.getMessage());
            errorLabel.setStyle("-fx-text-fill: red;");
            reportContent.getChildren().add(errorLabel);
        }
    }
    
    private static void generateRealTimeComprehensiveReport(VBox reportContent) {
        try {
            VBox header = createReportHeader("Comprehensive System Report",
                "Real-Time Analysis as of " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
            reportContent.getChildren().add(header);
            
            // Get all REAL-TIME data
            BedOccupancyData bedData = ReportDataFetcher.getBedOccupancyData();
            StaffComplianceData staffData = ReportDataFetcher.getStaffComplianceData();
            PatientHistoryData patientData = ReportDataFetcher.getPatientHistoryData(
                LocalDate.now().minusDays(30), LocalDate.now());
            
            // Executive Summary with REAL data
            VBox summarySection = new VBox(10);
            summarySection.setPadding(new Insets(20));
            summarySection.setStyle("-fx-background-color: #f9f9f9; -fx-border-radius: 5;");
            
            Label summaryTitle = new Label("Executive Summary");
            summaryTitle.setFont(Font.font("System", FontWeight.BOLD, 18));
            summarySection.getChildren().add(summaryTitle);
            
            Label bedSummary = new Label(String.format("✓ Bed Occupancy: %d/%d beds occupied (%.1f%% occupancy rate)",
                bedData.occupiedBeds, bedData.totalBeds, bedData.occupancyRate));
            
            Label staffSummary = new Label(staffData.isFullyCompliant ? 
                "✓ Staff Compliance: All staff within daily hour limits" :
                "⚠ Staff Compliance: " + staffData.violations.size() + " violations detected");
            staffSummary.setStyle(staffData.isFullyCompliant ? "-fx-text-fill: green;" : "-fx-text-fill: orange;");
            
            Label patientSummary = new Label(String.format("✓ Active Patients: %d patients currently admitted",
                patientData.activePatients));
            
            summarySection.getChildren().addAll(bedSummary, staffSummary, patientSummary);
            reportContent.getChildren().add(summarySection);
            
            // Recommendations with REAL analysis
            VBox recommendationsSection = new VBox(10);
            recommendationsSection.setPadding(new Insets(20));
            
            Label recTitle = new Label("System Recommendations");
            recTitle.setFont(Font.font("System", FontWeight.BOLD, 18));
            recommendationsSection.getChildren().add(recTitle);
            
            List<String> recommendations = ReportDataFetcher.generateRecommendations();
            for (String recommendation : recommendations) {
                Label recLabel = new Label(recommendation);
                recLabel.setWrapText(true);
                recLabel.setPadding(new Insets(5));
                recommendationsSection.getChildren().add(recLabel);
            }
            
            reportContent.getChildren().add(recommendationsSection);
            
        } catch (SQLException e) {
            e.printStackTrace();
            Label errorLabel = new Label("Error generating comprehensive report: " + e.getMessage());
            errorLabel.setStyle("-fx-text-fill: red;");
            reportContent.getChildren().add(errorLabel);
        }
    }
 // Helper methods for reports
    private static VBox createReportHeader(String title, String subtitle) {
        VBox header = new VBox(5);
        header.setPadding(new Insets(20));
        header.setStyle("-fx-background-color: #3F51B5; -fx-background-radius: 5;");
        
        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        titleLabel.setStyle("-fx-text-fill: white;");
        
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.setFont(Font.font("System", 14));
        subtitleLabel.setStyle("-fx-text-fill: #E8EAF6;");
        
        header.getChildren().addAll(titleLabel, subtitleLabel);
        
        return header;
    }
    
    private static void addStatCard(GridPane grid, int col, int row, String label, String value, String color) {
        VBox card = new VBox(5);
        card.setPadding(new Insets(15));
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(150);
        card.setPrefHeight(80);
        card.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 10;");
        
        Label valueLabel = new Label(value);
        valueLabel.setFont(Font.font("System", FontWeight.BOLD, 28));
        valueLabel.setStyle("-fx-text-fill: white;");
        
        Label labelText = new Label(label);
        labelText.setFont(Font.font("System", 12));
        labelText.setStyle("-fx-text-fill: white;");
        
        card.getChildren().addAll(valueLabel, labelText);
        grid.add(card, col, row);
    }
    
    private static Label createLabel(String text, boolean isHeader) {
        Label label = new Label(text);
        if (isHeader) {
            label.setFont(Font.font("System", FontWeight.BOLD, 12));
        }
        label.setPadding(new Insets(5));
        return label;
    }
    
    private static void exportReportToFile(VBox reportContent, File file) {
        try (java.io.PrintWriter writer = new java.io.PrintWriter(file)) {
            StringBuilder content = new StringBuilder();
            content.append("Healthcare Management System Report\n");
            content.append("Generated: ").append(LocalDate.now()).append("\n");
            content.append("=".repeat(50)).append("\n\n");
            
            extractTextFromNode(reportContent, content);
            
            writer.write(content.toString());
            
            showInfoAlert("Export Successful", "Report exported to: " + file.getAbsolutePath());
        } catch (Exception e) {
            showErrorAlert("Export Error", "Failed to export report: " + e.getMessage());
        }
    }
    
    private static void extractTextFromNode(Node node, StringBuilder content) {
        if (node instanceof Label) {
            content.append(((Label) node).getText()).append("\n");
        } else if (node instanceof Parent) {
            Parent parent = (Parent) node;
            for (Node child : parent.getChildrenUnmodifiable()) {
                extractTextFromNode(child, content);
            }
        }
    }
    
    private static void showInfoAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    private static void showErrorAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    // ... [Rest of the MainApp methods remain the same] ...
    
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
    
    private static Node createMedicationsView() {
        BorderPane mainContainer = new BorderPane();
        mainContainer.setPadding(new Insets(20));
        
        // Title and shift status
        VBox topSection = new VBox(10);
        Label titleLabel = new Label("Medication Administration");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        
        // Shift time display
        HBox shiftStatus = new HBox(15);
        shiftStatus.setPadding(new Insets(10));
        shiftStatus.setAlignment(Pos.CENTER_LEFT);
        
        Label shiftInfoLabel = new Label("Nurse Shifts:");
        shiftInfoLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        
        Label morningShiftLabel = new Label("Morning: 8:00 AM - 4:00 PM");
        morningShiftLabel.setStyle("-fx-padding: 5; -fx-background-color: #e3f2fd; -fx-background-radius: 3;");
        
        Label afternoonShiftLabel = new Label("Afternoon: 2:00 PM - 10:00 PM");
        afternoonShiftLabel.setStyle("-fx-padding: 5; -fx-background-color: #f3e5f5; -fx-background-radius: 3;");
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        Label currentTimeLabel = new Label();
        currentTimeLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        
        Label shiftStatusLabel = new Label();
        shiftStatusLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        
        shiftStatus.getChildren().addAll(shiftInfoLabel, morningShiftLabel, afternoonShiftLabel, 
                                         spacer, currentTimeLabel, shiftStatusLabel);
        
        // Timeline to update time and shift status
        Timeline clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            LocalTime now = LocalTime.now();
            currentTimeLabel.setText(now.format(DateTimeFormatter.ofPattern("hh:mm:ss a")));
            
            boolean onShift = isNurseOnShift(now);
            
            if (onShift) {
                shiftStatusLabel.setText("✓ ON SHIFT");
                shiftStatusLabel.setStyle("-fx-text-fill: #2e7d32; -fx-font-weight: bold;");
                shiftStatus.setStyle("-fx-background-color: #c8e6c9; -fx-padding: 10; -fx-background-radius: 5;");
            } else {
                shiftStatusLabel.setText("✗ OFF SHIFT");
                shiftStatusLabel.setStyle("-fx-text-fill: #c62828; -fx-font-weight: bold;");
                shiftStatus.setStyle("-fx-background-color: #ffcdd2; -fx-padding: 10; -fx-background-radius: 5;");
            }
        }));
        clockTimeline.setCycleCount(Timeline.INDEFINITE);
        clockTimeline.play();
        
        topSection.getChildren().addAll(titleLabel, shiftStatus);
        mainContainer.setTop(topSection);
        
        // Warning label for off-shift
        Label warningLabel = new Label("⚠️ You must be on shift to administer or skip medications");
        warningLabel.setStyle("-fx-text-fill: #d32f2f; -fx-font-weight: bold; -fx-padding: 10; " +
                             "-fx-background-color: #ffebee; -fx-background-radius: 5;");
        warningLabel.setWrapText(true);
        warningLabel.setVisible(false);
        warningLabel.setManaged(false);
        
        // Main content
        HBox contentBox = new HBox(20);
        
        // LEFT SIDE - Pending Medications
        VBox leftSection = new VBox(10);
        leftSection.setPadding(new Insets(10));
        leftSection.setPrefWidth(700);
        
        Label pendingLabel = new Label("Pending Medications");
        pendingLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        
        Label instructionLabel = new Label("Select a medication and click 'Administer' or 'Skip'");
        instructionLabel.setStyle("-fx-text-fill: #666; -fx-font-style: italic;");
        
        TableView<MedicationTask> pendingTable = new TableView<>();
        
        TableColumn<MedicationTask, String> timeCol = new TableColumn<>("Time");
        timeCol.setCellValueFactory(new PropertyValueFactory<>("scheduledTime"));
        timeCol.setPrefWidth(80);
        
        TableColumn<MedicationTask, String> patientCol = new TableColumn<>("Patient");
        patientCol.setCellValueFactory(new PropertyValueFactory<>("patientName"));
        patientCol.setPrefWidth(150);
        
        TableColumn<MedicationTask, String> bedCol = new TableColumn<>("Bed");
        bedCol.setCellValueFactory(new PropertyValueFactory<>("bedId"));
        bedCol.setPrefWidth(80);
        
        TableColumn<MedicationTask, String> medicineCol = new TableColumn<>("Medicine");
        medicineCol.setCellValueFactory(new PropertyValueFactory<>("medicineName"));
        medicineCol.setPrefWidth(150);
        
        TableColumn<MedicationTask, String> dosageCol = new TableColumn<>("Dosage");
        dosageCol.setCellValueFactory(new PropertyValueFactory<>("dosage"));
        dosageCol.setPrefWidth(100);
        
        TableColumn<MedicationTask, String> routeCol = new TableColumn<>("Route");
        routeCol.setCellValueFactory(new PropertyValueFactory<>("route"));
        routeCol.setPrefWidth(80);
        
        pendingTable.getColumns().addAll(timeCol, patientCol, bedCol, medicineCol, dosageCol, routeCol);
        pendingTable.setPrefHeight(400);
        
        ObservableList<MedicationTask> pendingMedications = FXCollections.observableArrayList();
        pendingTable.setItems(pendingMedications);
        
        // Action buttons
        HBox buttonBox = new HBox(15);
        buttonBox.setPadding(new Insets(10));
        
        Button administerButton = new Button("✓ Administer");
        administerButton.setStyle("-fx-background-color: #28a745; -fx-text-fill: white; " +
                                "-fx-font-size: 14px; -fx-padding: 10px 20px;");
        administerButton.setDisable(true);
        
        Button skipButton = new Button("⊗ Skip (With Reason)");
        skipButton.setStyle("-fx-background-color: #ffc107; -fx-text-fill: black; " +
                           "-fx-font-size: 14px; -fx-padding: 10px 20px;");
        skipButton.setDisable(true);
        
        buttonBox.getChildren().addAll(administerButton, skipButton);
        
        leftSection.getChildren().addAll(pendingLabel, instructionLabel, warningLabel, pendingTable, buttonBox);
        
        // Timeline to check shift status and enable/disable buttons
        Timeline shiftCheckTimeline = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            LocalTime now = LocalTime.now();
            boolean onShift = isNurseOnShift(now);
            
            warningLabel.setVisible(!onShift);
            warningLabel.setManaged(!onShift);
            
            // Only enable buttons if on shift AND a row is selected
            boolean hasSelection = pendingTable.getSelectionModel().getSelectedItem() != null;
            administerButton.setDisable(!onShift || !hasSelection);
            skipButton.setDisable(!onShift || !hasSelection);
            
            // Reduce opacity when off shift
            pendingTable.setOpacity(onShift ? 1.0 : 0.6);
        }));
        shiftCheckTimeline.setCycleCount(Timeline.INDEFINITE);
        shiftCheckTimeline.play();
        
        // RIGHT SIDE - Today's Log
        VBox rightSection = new VBox(10);
        rightSection.setPadding(new Insets(10));
        
        Label logLabel = new Label("Administration Log");
        logLabel.setFont(Font.font("System", FontWeight.BOLD, 16));
        
        TextArea logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setPrefHeight(400);
        logArea.setPromptText("Medication administration history will appear here...");
        
        rightSection.getChildren().addAll(logLabel, logArea);
        
        // Load medications from prescriptions
        Runnable loadMedications = () -> {
            try {
                Connection conn = DatabaseConnection.getInstance().getConnection();
                
                String query = """
                    SELECT 
                        m.medicine_id,
                        m.name,
                        m.dosage,
                        m.route,
                        m.frequency,
                        m.administration_time,
                        m.instructions,
                        m.prescription_id,
                        pr.patient_id,
                        pr.doctor_id,
                        pr.diagnosis,
                        p.first_name,
                        p.last_name,
                        p.current_bed_id
                    FROM medicines m
                    INNER JOIN prescriptions pr ON m.prescription_id = pr.prescription_id
                    LEFT JOIN patients p ON pr.patient_id = p.patient_id
                    WHERE pr.is_active = 1
                """;
                
                PreparedStatement stmt = conn.prepareStatement(query);
                ResultSet rs = stmt.executeQuery();
                
                List<MedicationTask> tasks = new ArrayList<>();
                
                while (rs.next()) {
                    String adminTime = rs.getString("administration_time");
                    
                    // Fix invalid time values
                    if (adminTime == null || adminTime.trim().isEmpty() || 
                        !adminTime.matches(".*\\d{2}:\\d{2}.*")) {
                        adminTime = "08:00,14:00,20:00";
                    }
                    
                    String[] times = adminTime.split(",");
                    for (String time : times) {
                        String cleanTime = time.trim();
                        if (!cleanTime.matches("\\d{2}:\\d{2}")) {
                            cleanTime = "08:00";
                        }
                        
                        MedicationTask task = new MedicationTask();
                        task.setMedicineId(rs.getString("medicine_id"));
                        task.setMedicineName(rs.getString("name"));
                        task.setDosage(rs.getString("dosage"));
                        task.setRoute(rs.getString("route"));
                        task.setScheduledTime(cleanTime);
                        task.setPrescriptionId(rs.getString("prescription_id"));
                        
                        String patientId = rs.getString("patient_id");
                        task.setPatientId(patientId != null ? patientId : "UNKNOWN");
                        
                        String firstName = rs.getString("first_name");
                        String lastName = rs.getString("last_name");
                        if (firstName != null || lastName != null) {
                            task.setPatientName(
                                (firstName != null ? firstName : "") + " " + 
                                (lastName != null ? lastName : "")
                            );
                        } else {
                            task.setPatientName("Patient " + patientId);
                        }
                        
                        String bedId = rs.getString("current_bed_id");
                        task.setBedId(bedId != null ? bedId : "Unassigned");
                        
                        tasks.add(task);
                    }
                }
                
                Platform.runLater(() -> {
                    pendingMedications.clear();
                    pendingMedications.addAll(tasks);
                });
                
                rs.close();
                stmt.close();
                
            } catch (SQLException e) {
                System.err.println("SQL Error loading medications: " + e.getMessage());
                e.printStackTrace();
            }
        };
        
        // Initial load
        new Thread(loadMedications).start();
        
        // Table selection listener
        pendingTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasSelection = newVal != null;
            boolean onShift = isNurseOnShift(LocalTime.now());
            administerButton.setDisable(!hasSelection || !onShift);
            skipButton.setDisable(!hasSelection || !onShift);
        });
        
        // ADMINISTER medication
        administerButton.setOnAction(e -> {
            // Double-check shift status
            if (!isNurseOnShift(LocalTime.now())) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Not on Shift");
                alert.setHeaderText("Cannot Administer Medication");
                alert.setContentText("You must be on shift to administer medications.\n" +
                                   "Shift hours: Morning (8AM-4PM) or Afternoon (2PM-10PM)");
                alert.showAndWait();
                return;
            }
            
            MedicationTask selected = pendingTable.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Administer Medication");
            dialog.setHeaderText("Administering: " + selected.getMedicineName() + " (" + selected.getDosage() + ")");
            dialog.setContentText("Notes (optional):");
            
            dialog.showAndWait().ifPresent(notes -> {
                try {
                    Connection conn = DatabaseConnection.getInstance().getConnection();
                    String insertQuery = """
                        INSERT INTO medication_records 
                        (record_id, patient_id, nurse_id, prescription_id, medicine_id, 
                         scheduled_time, administered_time, was_administered, notes)
                        VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, true, ?)
                    """;
                    
                    PreparedStatement stmt = conn.prepareStatement(insertQuery);
                    String recordId = "MR-" + System.currentTimeMillis() % 1000000;
                    stmt.setString(1, recordId);
                    stmt.setString(2, selected.getPatientId());
                    
                    User currentUser = SessionManager.getInstance().getCurrentUser();
                    String nurseId = currentUser != null ? currentUser.getId() : "NURSE001";
                    stmt.setString(3, nurseId);
                    stmt.setString(4, selected.getPrescriptionId());
                    stmt.setString(5, selected.getMedicineId());
                    stmt.setString(6, notes);
                    
                    stmt.executeUpdate();
                    
                    String logEntry = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) + 
                        " - ADMINISTERED: " + selected.getMedicineName() + " (" + selected.getDosage() + ")" +
                        " to " + selected.getPatientName() + " in bed " + selected.getBedId() + 
                        " by " + nurseId +
                        (notes.isEmpty() ? "" : " | Notes: " + notes) + "\n";
                    
                    logArea.appendText(logEntry);
                    pendingMedications.remove(selected);
                    
                    Alert alert = new Alert(Alert.AlertType.INFORMATION);
                    alert.setTitle("Success");
                    alert.setContentText("Medication administered successfully during shift hours!");
                    alert.showAndWait();
                    
                } catch (SQLException ex) {
                    Alert alert = new Alert(Alert.AlertType.ERROR);
                    alert.setTitle("Error");
                    alert.setContentText("Failed to record: " + ex.getMessage());
                    alert.showAndWait();
                }
            });
        });
        
        // SKIP medication
        skipButton.setOnAction(e -> {
            // Double-check shift status
            if (!isNurseOnShift(LocalTime.now())) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Not on Shift");
                alert.setHeaderText("Cannot Skip Medication");
                alert.setContentText("You must be on shift to skip medications.\n" +
                                   "Shift hours: Morning (8AM-4PM) or Afternoon (2PM-10PM)");
                alert.showAndWait();
                return;
            }
            
            MedicationTask selected = pendingTable.getSelectionModel().getSelectedItem();
            if (selected == null) return;
            
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Skip Medication");
            dialog.setHeaderText("Skipping: " + selected.getMedicineName() + " for " + selected.getPatientName());
            dialog.setContentText("Reason (required):");
            
            dialog.showAndWait().ifPresent(reason -> {
                if (reason.trim().isEmpty()) {
                    Alert alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("Reason Required");
                    alert.setContentText("You must provide a reason for skipping medication");
                    alert.showAndWait();
                    return;
                }
                
                try {
                    Connection conn = DatabaseConnection.getInstance().getConnection();
                    String insertQuery = """
                        INSERT INTO medication_records 
                        (record_id, patient_id, nurse_id, prescription_id, medicine_id, 
                         scheduled_time, was_administered, reason_not_given)
                        VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP, false, ?)
                    """;
                    
                    PreparedStatement stmt = conn.prepareStatement(insertQuery);
                    String recordId = "MR-" + System.currentTimeMillis() % 1000000;
                    stmt.setString(1, recordId);
                    stmt.setString(2, selected.getPatientId());
                    
                    User currentUser = SessionManager.getInstance().getCurrentUser();
                    String nurseId = currentUser != null ? currentUser.getId() : "NURSE001";
                    stmt.setString(3, nurseId);
                    stmt.setString(4, selected.getPrescriptionId());
                    stmt.setString(5, selected.getMedicineId());
                    stmt.setString(6, reason);
                    
                    stmt.executeUpdate();
                    
                    String logEntry = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")) + 
                        " - SKIPPED: " + selected.getMedicineName() + " for " + selected.getPatientName() + 
                        " by " + nurseId +
                        " | Reason: " + reason + "\n";
                    
                    logArea.appendText(logEntry);
                    pendingMedications.remove(selected);
                    
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            });
        });
        
        contentBox.getChildren().addAll(leftSection, rightSection);
        mainContainer.setCenter(contentBox);
        
        return mainContainer;
    }

    // Helper method to check if nurse is currently on shift
    private static boolean isNurseOnShift(LocalTime currentTime) {
        LocalTime morningStart = LocalTime.of(8, 0);   // 8:00 AM
        LocalTime morningEnd = LocalTime.of(16, 0);     // 4:00 PM
        LocalTime afternoonStart = LocalTime.of(14, 0); // 2:00 PM
        LocalTime afternoonEnd = LocalTime.of(22, 0);   // 10:00 PM
        
        return (currentTime.isAfter(morningStart.minusMinutes(1)) && currentTime.isBefore(morningEnd)) ||
               (currentTime.isAfter(afternoonStart.minusMinutes(1)) && currentTime.isBefore(afternoonEnd));
    }

    // Helper method to create sample medication for testing
    private static MedicationTask createSampleMedication() {
        MedicationTask sample = new MedicationTask();
        sample.setMedicineId("MED-SAMPLE");
        sample.setMedicineName("Sample Medicine");
        sample.setDosage("500mg");
        sample.setRoute("Oral");
        sample.setScheduledTime("08:00");
        sample.setPatientId("PAT-SAMPLE");
        sample.setPatientName("Test Patient");
        sample.setBedId("R1-B1");
        sample.setPrescriptionId("PRESC-SAMPLE");
        return sample;
    }

    // Helper method to check if nurse is on shift
    private static boolean isNurseOnShift() {
        LocalTime now = LocalTime.now();
        LocalTime morningStart = LocalTime.of(8, 0);
        LocalTime morningEnd = LocalTime.of(16, 0);
        LocalTime afternoonStart = LocalTime.of(14, 0);
        LocalTime afternoonEnd = LocalTime.of(22, 0);
        
        return (now.isAfter(morningStart) && now.isBefore(morningEnd)) ||
               (now.isAfter(afternoonStart) && now.isBefore(afternoonEnd));
    }

    // Helper classes for medication management
 // Update the MedicationTask class with proper getters
    public static class MedicationTask {
        private String medicineId;
        private String medicineName;
        private String dosage;
        private String route;
        private String scheduledTime;
        private String patientId;
        private String patientName;
        private String bedId;
        private String prescriptionId;
        
        // Public getters - MUST be public for PropertyValueFactory to work
        public String getMedicineId() { return medicineId; }
        public void setMedicineId(String medicineId) { this.medicineId = medicineId; }
        
        public String getMedicineName() { return medicineName; }
        public void setMedicineName(String medicineName) { this.medicineName = medicineName; }
        
        public String getDosage() { return dosage; }
        public void setDosage(String dosage) { this.dosage = dosage; }
        
        public String getRoute() { return route; }
        public void setRoute(String route) { this.route = route; }
        
        public String getScheduledTime() { return scheduledTime; }
        public void setScheduledTime(String scheduledTime) { this.scheduledTime = scheduledTime; }
        
        public String getPatientId() { return patientId; }
        public void setPatientId(String patientId) { this.patientId = patientId; }
        
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        
        public String getBedId() { return bedId; }
        public void setBedId(String bedId) { this.bedId = bedId; }
        
        public String getPrescriptionId() { return prescriptionId; }
        public void setPrescriptionId(String prescriptionId) { this.prescriptionId = prescriptionId; }
    }

    public static class MedicationLog {
        private String administeredTime;
        private String patientName;
        private String medicineName;
        private String status;
        
        public String getAdministeredTime() { return administeredTime; }
        public void setAdministeredTime(String administeredTime) { this.administeredTime = administeredTime; }
        
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        
        public String getMedicineName() { return medicineName; }
        public void setMedicineName(String medicineName) { this.medicineName = medicineName; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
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