// ============= DashboardController.java =============
package com.rmit.healthcare.controller;

import com.rmit.healthcare.model.Staff;
import com.rmit.healthcare.model.User;
import com.rmit.healthcare.util.SessionManager;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import com.rmit.healthcare.MainApp;
import com.rmit.healthcare.model.*;
import com.rmit.healthcare.service.CareHome;
import com.rmit.healthcare.util.SessionManager;
import com.rmit.healthcare.dao.*;
import java.net.URL;
import java.util.*;
import java.io.IOException;
import java.sql.SQLException;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

/**
 * Main dashboard controller managing the healthcare system UI.
 * Design Decision: Central controller coordinating different views based on user role.
 */
public class DashboardController implements Initializable {
    
    @FXML private Label welcomeLabel;
    @FXML private Label roleLabel;
    @FXML private Button logoutButton;
    @FXML private TabPane mainTabPane;
    
    // Tabs
    @FXML private Tab bedViewTab;
    @FXML private Tab patientsTab;
    @FXML private Tab prescriptionsTab;
    @FXML private Tab staffTab;
    @FXML private Tab reportsTab;
    
    // Bed View Components
    @FXML private GridPane ward1Grid;
    @FXML private GridPane ward2Grid;
    @FXML private Label ward1OccupancyLabel;
    @FXML private Label ward2OccupancyLabel;
    
    // Patient Management Components
    @FXML private TableView<Patient> patientTable;
    @FXML private TextField patientSearchField;
    @FXML private Button admitPatientButton;
    @FXML private Button dischargePatientButton;
    @FXML private Button transferPatientButton;
    
    // Prescription Components
    @FXML private ComboBox<Patient> prescriptionPatientCombo;
    @FXML private TextArea diagnosisArea;
    @FXML private VBox medicineListBox;
    @FXML private Button addPrescriptionButton;
    @FXML private Button administerMedicationButton;
    
    // Staff Management Components
    @FXML private TableView<Staff> staffTable;
    @FXML private Button addStaffButton;
    @FXML private Button editStaffButton;
    @FXML private Button manageShiftsButton;
    
    private CareHome careHome;
    private Staff currentUser;
    private BedDAO bedDAO;
    private PatientDAO patientDAO;
    private Map<String, Rectangle> bedRectangles;
    
    @Override
    public void initialize(URL url, ResourceBundle rb) {
        careHome = CareHome.getInstance();
        currentUser = SessionManager.getInstance().getCurrentStaff();
        bedDAO = new BedDAO();
        patientDAO = new PatientDAO();
        bedRectangles = new HashMap<>();
        
        setupUserInterface();
        setupBedView();
        loadData();
        configureAccessControl();
    }
    
    private void setupUserInterface() {
        welcomeLabel.setText("Welcome, " + currentUser.getName());
        roleLabel.setText("Role: " + currentUser.getRole());
        
        // Setup logout
        logoutButton.setOnAction(e -> handleLogout());
    }
    
    private void setupBedView() {
        try {
            List<Ward> wards = bedDAO.getWardsWithRooms();
            
            for (Ward ward : wards) {
                GridPane wardGrid = ward.getWardId().equals("W1") ? ward1Grid : ward2Grid;
                wardGrid.getChildren().clear();
                wardGrid.setHgap(10);
                wardGrid.setVgap(10);
                wardGrid.setPadding(new Insets(10));
                
                int col = 0;
                int row = 0;
                
                for (Room room : ward.getRooms()) {
                    VBox roomBox = createRoomView(room);
                    wardGrid.add(roomBox, col, row);
                    
                    col++;
                    if (col >= 3) {
                        col = 0;
                        row++;
                    }
                }
                
                updateOccupancy(ward);
            }
        } catch (SQLException e) {
            showError("Error loading bed view", e.getMessage());
        }
    }
    
    private VBox createRoomView(Room room) {
        VBox roomBox = new VBox(5);
        roomBox.setStyle("-fx-border-color: #333; -fx-border-width: 1; -fx-padding: 5;");
        roomBox.setAlignment(Pos.CENTER);
        
        Label roomLabel = new Label("Room " + room.getRoomId());
        roomLabel.setStyle("-fx-font-weight: bold;");
        roomBox.getChildren().add(roomLabel);
        
        GridPane bedGrid = new GridPane();
        bedGrid.setHgap(5);
        bedGrid.setVgap(5);
        bedGrid.setAlignment(Pos.CENTER);
        
        int bedIndex = 0;
        for (Bed bed : room.getBeds()) {
            Rectangle bedRect = createBedRectangle(bed);
            bedRectangles.put(bed.getBedId(), bedRect);
            
            VBox bedBox = new VBox(2);
            bedBox.setAlignment(Pos.CENTER);
            bedBox.getChildren().add(bedRect);
            
            Text bedLabel = new Text(bed.getBedId().substring(bed.getBedId().lastIndexOf("-") + 1));
            bedLabel.setStyle("-fx-font-size: 10;");
            bedBox.getChildren().add(bedLabel);
            
            // Add click handler
            bedBox.setOnMouseClicked(e -> handleBedClick(bed));
            
            int row = bedIndex / 2;
            int col = bedIndex % 2;
            bedGrid.add(bedBox, col, row);
            bedIndex++;
        }
        
        roomBox.getChildren().add(bedGrid);
        
        // Add room info
        Label capacityLabel = new Label(room.getOccupiedCount() + "/" + room.getCapacity());
        capacityLabel.setStyle("-fx-font-size: 11;");
        roomBox.getChildren().add(capacityLabel);
        
        if (room.isIsolationRoom()) {
            Label isoLabel = new Label("ISOLATION");
            isoLabel.setStyle("-fx-text-fill: red; -fx-font-size: 10;");
            roomBox.getChildren().add(isoLabel);
        }
        
        return roomBox;
    }
    
    private Rectangle createBedRectangle(Bed bed) {
        Rectangle rect = new Rectangle(40, 30);
        rect.setStrokeWidth(2);
        
        if (bed.isOccupied()) {
            Patient patient = bed.getOccupant();
            if (patient != null) {
                // Color based on gender
                rect.setFill(patient.getGender().equals("M") ? Color.LIGHTBLUE : Color.PINK);
                rect.setStroke(Color.BLACK);
                
                // Add tooltip
                Tooltip tooltip = new Tooltip(
                    "Patient: " + patient.getName() + "\n" +
                    "Age: " + patient.getAge() + "\n" +
                    "Condition: " + patient.getMedicalCondition()
                );
                Tooltip.install(rect, tooltip);
            }
        } else if (!bed.isAvailable()) {
            rect.setFill(Color.GRAY);
            rect.setStroke(Color.DARKGRAY);
        } else {
            rect.setFill(Color.WHITE);
            rect.setStroke(Color.GREEN);
        }
        
        return rect;
    }
    
    private void handleBedClick(Bed bed) {
        if (bed.isOccupied() && bed.getOccupant() != null) {
            showPatientDetails(bed.getOccupant());
        } else if (bed.isAvailable() && !bed.isOccupied()) {
            if (currentUser.canManagePatients()) {
                showAdmitPatientDialog(bed);
            }
        }
    }
    
    private void showPatientDetails(Patient patient) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Patient Details");
        alert.setHeaderText("Patient: " + patient.getName());
        
        String details = String.format(
            "ID: %s\nAge: %d\nGender: %s\nAdmission Date: %s\n" +
            "Medical Condition: %s\nNeeds Isolation: %s\nBed: %s",
            patient.getId(),
            patient.getAge(),
            patient.getGender(),
            patient.getAdmissionDate(),
            patient.getMedicalCondition(),
            patient.needsIsolation() ? "Yes" : "No",
            patient.getCurrentBedId()
        );
        
        alert.setContentText(details);
        
        // Add action buttons based on user role
        if (currentUser instanceof Nurse) {
            ButtonType transferBtn = new ButtonType("Transfer Patient");
            alert.getButtonTypes().add(transferBtn);
        }
        if (currentUser instanceof Doctor) {
            ButtonType prescribeBtn = new ButtonType("Add Prescription");
            alert.getButtonTypes().add(prescribeBtn);
        }
        
        alert.showAndWait();
    }
    
    private void showAdmitPatientDialog(Bed bed) {
        Dialog<Patient> dialog = new Dialog<>();
        dialog.setTitle("Admit New Patient");
        dialog.setHeaderText("Admit patient to bed: " + bed.getBedId());
        
        // Create form
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        
        TextField idField = new TextField();
        TextField nameField = new TextField();
        TextField ageField = new TextField();
        ComboBox<String> genderCombo = new ComboBox<>();
        genderCombo.setItems(FXCollections.observableArrayList("M", "F"));
        TextArea conditionArea = new TextArea();
        conditionArea.setPrefRowCount(3);
        CheckBox isolationCheck = new CheckBox("Needs Isolation");
        
        grid.add(new Label("Patient ID:"), 0, 0);
        grid.add(idField, 1, 0);
        grid.add(new Label("Name:"), 0, 1);
        grid.add(nameField, 1, 1);
        grid.add(new Label("Age:"), 0, 2);
        grid.add(ageField, 1, 2);
        grid.add(new Label("Gender:"), 0, 3);
        grid.add(genderCombo, 1, 3);
        grid.add(new Label("Medical Condition:"), 0, 4);
        grid.add(conditionArea, 1, 4);
        grid.add(isolationCheck, 1, 5);
        
        dialog.getDialogPane().setContent(grid);
        
        ButtonType admitButton = new ButtonType("Admit", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(admitButton, ButtonType.CANCEL);
        
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == admitButton) {
                try {
                    Patient patient = new Patient(
                        idField.getText(),
                        nameField.getText(),
                        Integer.parseInt(ageField.getText()),
                        genderCombo.getValue(),
                        conditionArea.getText(),
                        isolationCheck.isSelected()
                    );
                    
                    careHome.admitPatient(patient, bed.getBedId());
                    setupBedView(); // Refresh view
                    return patient;
                    
                } catch (Exception e) {
                    showError("Admission Error", e.getMessage());
                }
            }
            return null;
        });
        
        dialog.showAndWait();
    }
    
    private void updateOccupancy(Ward ward) {
        int occupied = ward.getOccupiedBeds();
        int total = ward.getTotalBeds();
        double occupancyRate = (double) occupied / total * 100;
        
        Label label = ward.getWardId().equals("W1") ? ward1OccupancyLabel : ward2OccupancyLabel;
        label.setText(String.format("Occupancy: %d/%d (%.1f%%)", occupied, total, occupancyRate));
        
        // Color code based on occupancy
        if (occupancyRate > 90) {
            label.setTextFill(Color.RED);
        } else if (occupancyRate > 75) {
            label.setTextFill(Color.ORANGE);
        } else {
            label.setTextFill(Color.GREEN);
        }
    }
    
    private void loadData() {
        // Load patients
        loadPatients();
        
        // Load staff
        loadStaff();
        
        // Schedule auto-refresh
        scheduleAutoRefresh();
    }
    
    private void loadPatients() {
        try {
            List<Patient> patients = patientDAO.getAllActivePatients();
            ObservableList<Patient> patientList = FXCollections.observableArrayList(patients);
            
            if (patientTable != null) {
                patientTable.setItems(patientList);
            }
            
            if (prescriptionPatientCombo != null) {
                prescriptionPatientCombo.setItems(patientList);
            }
        } catch (SQLException e) {
            showError("Error loading patients", e.getMessage());
        }
    }
    
    private void loadStaff() {
        try {
            List<Staff> staff = careHome.getAllStaff();
            ObservableList<Staff> staffList = FXCollections.observableArrayList(staff);
            
            if (staffTable != null) {
                staffTable.setItems(staffList);
            }
        } catch (SQLException e) {
            showError("Error loading staff", e.getMessage());
        }
    }
    
    private void configureAccessControl() {
        // Configure UI based on user role
        if (currentUser instanceof Doctor) {
            staffTab.setDisable(true);
            administerMedicationButton.setDisable(true);
        } else if (currentUser instanceof Nurse) {
            staffTab.setDisable(true);
            addPrescriptionButton.setDisable(true);
            admitPatientButton.setDisable(true);
            dischargePatientButton.setDisable(true);
        } else if (currentUser instanceof Manager) {
            addPrescriptionButton.setDisable(true);
            administerMedicationButton.setDisable(true);
        }
    }
    
    private void scheduleAutoRefresh() {
        // Auto-refresh bed view every 30 seconds
        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(30),
                e -> setupBedView()
            )
        );
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();
    }
    
    @FXML
    private void handleLogout() {
        SessionManager.getInstance().endSession();
        MainApp.showLoginScreen();
    }
    
    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.showAndWait();
    }
}