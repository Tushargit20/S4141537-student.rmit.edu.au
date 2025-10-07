package com.rmit.healthcare.controller;

import com.rmit.healthcare.model.*;
import com.rmit.healthcare.service.*;
import com.rmit.healthcare.dao.*;
import com.rmit.healthcare.util.SessionManager;
import com.rmit.healthcare.exception.*;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;

import java.net.URL;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import java.util.Date;
import java.util.logging.Logger;
import java.util.logging.Level;

public class PatientController implements Initializable {
    private static final Logger LOGGER = Logger.getLogger(PatientController.class.getName());
    
    // FXML Table Components
    @FXML private TableView<Patient> patientTable;
    @FXML private TableColumn<Patient, String> idColumn;
    @FXML private TableColumn<Patient, String> nameColumn;
    @FXML private TableColumn<Patient, Integer> ageColumn;
    @FXML private TableColumn<Patient, String> genderColumn;
    @FXML private TableColumn<Patient, String> bedColumn;
    @FXML private TableColumn<Patient, String> statusColumn;
    
    // FXML Search/Filter Components
    @FXML private TextField searchField;
    @FXML private ComboBox<String> filterComboBox;
    @FXML private Label patientCountLabel;
    
    // FXML Patient Detail Fields
    @FXML private TextField patientIdField;
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private DatePicker dobPicker;
    @FXML private RadioButton maleRadio;
    @FXML private RadioButton femaleRadio;
    @FXML private ToggleGroup genderGroup;
    @FXML private TextField medicareField;
    @FXML private TextField phoneField;
    @FXML private TextField emergencyContactField;
    @FXML private TextField emergencyPhoneField;
    @FXML private TextArea medicalConditionArea;
    @FXML private CheckBox needsIsolationCheckbox;
    
    // FXML Bed Assignment Components
    @FXML private VBox bedAssignmentSection;
    @FXML private Label currentBedLabel;
    @FXML private ComboBox<String> wardComboBox;
    @FXML private ComboBox<String> roomComboBox;
    @FXML private ComboBox<String> bedComboBox;
    @FXML private Button assignBedButton;
    
    // FXML Action Buttons
    @FXML private Button admitButton;
    @FXML private Button saveButton;
    @FXML private Button cancelButton;
    @FXML private Button dischargeButton;
    @FXML private Button editButton;
    
    // FXML Activity Log Table
    @FXML private TableView activityLogTable;
    @FXML private TableColumn logTimeColumn;
    @FXML private TableColumn logActionColumn;
    @FXML private TableColumn logStaffColumn;
    @FXML private TableColumn logDetailsColumn;
    
    // FXML Status Labels
    @FXML private Label statusMessageLabel;
    @FXML private Label lastUpdatedLabel;
    @FXML private Label roleInfoLabel;
    
    // Data
    private ObservableList<Patient> patientList;
    private Patient selectedPatient;
    private boolean isEditing = false;
    private boolean isAddingNew = false;
    private String userRole;
    private boolean hasEditAccess = false;
    
    // Services and DAOs
    private CareHome careHome;
    private PatientDAO patientDAO;
    private BedDAO bedDAO;
    private Staff currentUser;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        LOGGER.info("PatientController initializing...");
        
        // Initialize services
        careHome = CareHome.getInstance();
        
        // Get current user and determine role
        currentUser = SessionManager.getInstance().getCurrentStaff();
        if (currentUser == null) {
            // Try to get User object
            User user = SessionManager.getInstance().getCurrentUser();
            if (user != null) {
                userRole = user.getRole();
                LOGGER.info("User role from User object: " + userRole);
            } else {
                LOGGER.warning("No user in session, creating default");
                currentUser = new Manager("MGR001", "Default Manager", 45, "M", "admin", "admin123");
                SessionManager.getInstance().setCurrentStaff(currentUser);
                careHome.setCurrentUser(currentUser);
                userRole = "ADMIN";
            }
        } else {
            userRole = currentUser.getRole();
            LOGGER.info("User role from Staff object: " + userRole);
        }
        
        // Set access permissions based on role
        configureRoleBasedAccess();
        
        // Initialize DAOs
        initializeDAOs();
        
        // Initialize patient list
        patientList = FXCollections.observableArrayList();
        
        // Setup UI components
        setupTables();
        setupFilters();
        if (hasEditAccess) {
            setupBedCombos();
        }
        setupFormValidation();
        
        // Load initial data
        loadPatientsFromDatabase();
        updatePatientCount();
        
        // Test database connection
        testDatabaseConnection();
        
        LOGGER.info("PatientController initialized for role: " + userRole);
    }
    
    private void configureRoleBasedAccess() {
        // Determine edit access based on role
        hasEditAccess = !("DOCTOR".equals(userRole));
        
        LOGGER.info("Configuring access for role: " + userRole + ", Edit Access: " + hasEditAccess);
        
        // Configure UI based on role
        if ("DOCTOR".equals(userRole)) {
            // DOCTOR - Read-only access
            configureReadOnlyAccess();
        } else if ("NURSE".equals(userRole)) {
            // NURSE - Limited edit access (no admit/discharge)
            configureNurseAccess();
        } else if ("RECEPTIONIST".equals(userRole)) {
            // RECEPTIONIST - Can admit but not discharge
            configureReceptionistAccess();
        } else {
            // ADMIN/MANAGER - Full access
            configureFullAccess();
        }
        
        // Update role info label if exists
        if (roleInfoLabel != null) {
            roleInfoLabel.setText("Logged in as: " + userRole);
            if ("DOCTOR".equals(userRole)) {
                roleInfoLabel.setStyle("-fx-text-fill: #17a2b8; -fx-font-weight: bold;");
                statusMessageLabel.setText("ℹ️ Read-only access - You can view patient details only");
            }
        }
    }
    
    private void configureReadOnlyAccess() {
        // Hide all edit/action buttons for doctors
        if (admitButton != null) {
            admitButton.setVisible(false);
            admitButton.setManaged(false);
        }
        
        if (saveButton != null) {
            saveButton.setVisible(false);
            saveButton.setManaged(false);
        }
        
        if (cancelButton != null) {
            cancelButton.setVisible(false);
            cancelButton.setManaged(false);
        }
        
        if (dischargeButton != null) {
            dischargeButton.setVisible(false);
            dischargeButton.setManaged(false);
        }
        
        if (editButton != null) {
            editButton.setVisible(false);
            editButton.setManaged(false);
        }
        
        // Hide bed assignment section
        if (bedAssignmentSection != null) {
            bedAssignmentSection.setVisible(false);
            bedAssignmentSection.setManaged(false);
        }
        
        if (assignBedButton != null) {
            assignBedButton.setVisible(false);
            assignBedButton.setManaged(false);
        }
        
        // Hide bed combo boxes
        if (wardComboBox != null) {
            wardComboBox.setVisible(false);
            wardComboBox.setManaged(false);
        }
        
        if (roomComboBox != null) {
            roomComboBox.setVisible(false);
            roomComboBox.setManaged(false);
        }
        
        if (bedComboBox != null) {
            bedComboBox.setVisible(false);
            bedComboBox.setManaged(false);
        }
        
        // Make all fields non-editable
        makeFieldsReadOnly();
    }
    
    private void configureNurseAccess() {
        // Nurses can edit patient details and assign beds but not admit/discharge
        if (admitButton != null) {
            admitButton.setVisible(false);
            admitButton.setManaged(false);
        }
        
        if (dischargeButton != null) {
            dischargeButton.setVisible(false);
            dischargeButton.setManaged(false);
        }
        
        // Keep save, cancel, edit buttons visible
        if (editButton != null) {
            editButton.setVisible(true);
        }
    }
    
    private void configureReceptionistAccess() {
        // Receptionists can admit patients but not discharge
        if (dischargeButton != null) {
            dischargeButton.setVisible(false);
            dischargeButton.setManaged(false);
        }
        
        // Keep admit button visible
        if (admitButton != null) {
            admitButton.setVisible(true);
        }
    }
    
    private void configureFullAccess() {
        // Admin/Manager have full access - all buttons visible
        if (admitButton != null) admitButton.setVisible(true);
        if (saveButton != null) saveButton.setVisible(true);
        if (cancelButton != null) cancelButton.setVisible(true);
        if (dischargeButton != null) dischargeButton.setVisible(true);
        if (editButton != null) editButton.setVisible(true);
        if (bedAssignmentSection != null) bedAssignmentSection.setVisible(true);
        if (assignBedButton != null) assignBedButton.setVisible(true);
    }
    
    private void makeFieldsReadOnly() {
        if (firstNameField != null) firstNameField.setEditable(false);
        if (lastNameField != null) lastNameField.setEditable(false);
        if (dobPicker != null) dobPicker.setDisable(true);
        if (maleRadio != null) maleRadio.setDisable(true);
        if (femaleRadio != null) femaleRadio.setDisable(true);
        if (medicareField != null) medicareField.setEditable(false);
        if (phoneField != null) phoneField.setEditable(false);
        if (emergencyContactField != null) emergencyContactField.setEditable(false);
        if (emergencyPhoneField != null) emergencyPhoneField.setEditable(false);
        if (medicalConditionArea != null) medicalConditionArea.setEditable(false);
        if (needsIsolationCheckbox != null) needsIsolationCheckbox.setDisable(true);
    }
    
    @FXML
    private void editPatient() {
        if ("DOCTOR".equals(userRole)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", 
                "Doctors have read-only access to patient records");
            return;
        }
        
        if (selectedPatient == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", 
                "Please select a patient to edit");
            return;
        }
        
        isEditing = true;
        enableFormEditing(true);
        statusMessageLabel.setText("Editing patient details...");
    }
    
    private void initializeDAOs() {
        try {
            patientDAO = new PatientDAO();
            bedDAO = new BedDAO();
            LOGGER.info("DAOs initialized successfully");
        } catch (Exception e) {
            LOGGER.severe("Error initializing DAOs: " + e.getMessage());
            showAlert(Alert.AlertType.WARNING, "Database Warning", 
                "Database connection failed. Working in offline mode.");
        }
    }
    
    private void setupTables() {
        if (patientTable == null) {
            LOGGER.severe("patientTable is null!");
            return;
        }
        
        // Setup patient table columns
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        ageColumn.setCellValueFactory(new PropertyValueFactory<>("age"));
        genderColumn.setCellValueFactory(new PropertyValueFactory<>("gender"));
        
        bedColumn.setCellValueFactory(cellData -> {
            String bedId = cellData.getValue().getCurrentBedId();
            return new SimpleStringProperty(bedId != null ? bedId : "Not Assigned");
        });
        
        statusColumn.setCellValueFactory(cellData -> 
            new SimpleStringProperty(cellData.getValue().isDischarged() ? "Discharged" : "Active"));
        
        patientTable.setItems(patientList);
        
        // Add selection listener
        patientTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldSelection, newSelection) -> {
                if (newSelection != null && !isAddingNew) {
                    selectedPatient = newSelection;
                    displayPatientDetails(newSelection);
                    if (!hasEditAccess) {
                        makeFieldsReadOnly();
                    } else {
                        enableFormEditing(false);
                    }
                }
            }
        );
    }
    
    private void setupFilters() {
        if (filterComboBox != null) {
            filterComboBox.setItems(FXCollections.observableArrayList(
                "All Wards", "Ward 1", "Ward 2", "Unassigned"
            ));
            filterComboBox.setValue("All Wards");
            filterComboBox.setOnAction(e -> filterPatients());
        }
        
        if (searchField != null) {
            searchField.textProperty().addListener((obs, old, text) -> filterPatients());
        }
    }
    
    private void setupBedCombos() {
        if (wardComboBox != null) {
            wardComboBox.setItems(FXCollections.observableArrayList("Ward 1", "Ward 2"));
            
            wardComboBox.setOnAction(e -> {
                String ward = wardComboBox.getValue();
                if (ward != null) {
                    loadRoomsForWard(ward);
                }
            });
        }
        
        if (roomComboBox != null) {
            roomComboBox.setOnAction(e -> {
                String room = roomComboBox.getValue();
                if (room != null) {
                    loadBedsForRoom(room);
                }
            });
        }
    }
    
    private void setupFormValidation() {
        // Add validation listeners only if user has edit access
        if (hasEditAccess) {
            if (firstNameField != null) {
                firstNameField.textProperty().addListener((obs, old, text) -> validateForm());
            }
            if (lastNameField != null) {
                lastNameField.textProperty().addListener((obs, old, text) -> validateForm());
            }
        }
    }
    
    private boolean validateForm() {
        if (!hasEditAccess) return false;
        
        boolean isValid = true;
        
        if (firstNameField.getText().trim().isEmpty()) {
            isValid = false;
        }
        
        if (saveButton != null) {
            saveButton.setDisable(!isValid || !isEditing);
        }
        
        return isValid;
    }
    
    private void loadRoomsForWard(String ward) {
        ObservableList<String> rooms = FXCollections.observableArrayList();
        if (ward.equals("Ward 1")) {
            rooms.addAll("R1", "R2", "R3", "R4", "R5", "R6");
        } else if (ward.equals("Ward 2")) {
            rooms.addAll("R7", "R8", "R9", "R10", "R11", "R12");
        }
        roomComboBox.setItems(rooms);
    }
    
    private void loadBedsForRoom(String room) {
        ObservableList<String> beds = FXCollections.observableArrayList();
        
        try {
            Connection conn = DatabaseConnection.getInstance().getConnection();
            
            PreparedStatement stmt = conn.prepareStatement(
                "SELECT bed_id FROM beds WHERE room_id = ? AND is_occupied = 0"
            );
            stmt.setString(1, room);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                beds.add(rs.getString("bed_id"));
            }
            
            if (beds.isEmpty()) {
                // Create beds
                for (int i = 1; i <= 3; i++) {
                    String bedId = room + "-B" + i;
                    beds.add(bedId);
                    
                    PreparedStatement insertStmt = conn.prepareStatement(
                        "INSERT IGNORE INTO beds (bed_id, room_id, bed_number, is_occupied) VALUES (?, ?, ?, 0)"
                    );
                    insertStmt.setString(1, bedId);
                    insertStmt.setString(2, room);
                    insertStmt.setInt(3, i);
                    insertStmt.executeUpdate();
                }
            }
        } catch (SQLException e) {
            LOGGER.warning("Error loading beds: " + e.getMessage());
            // Fallback
            for (int i = 1; i <= 3; i++) {
                beds.add(room + "-B" + i);
            }
        }
        
        bedComboBox.setItems(beds);
    }
    
    private void loadPatientsFromDatabase() {
        try {
            if (patientDAO != null) {
                List<Patient> patients = patientDAO.getAllActivePatients();
                patientList.clear();
                patientList.addAll(patients);
                LOGGER.info("Loaded " + patients.size() + " patients from database");
                
                if (patients.isEmpty()) {
                    // Add sample patients if database is empty
                    addSamplePatients();
                }
            } else {
                LOGGER.warning("PatientDAO is null, loading sample data");
                addSamplePatients();
            }
        } catch (Exception e) {
            LOGGER.severe("Error loading patients from database: " + e.getMessage());
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Database Error", 
                "Failed to load patients: " + e.getMessage());
            addSamplePatients();
        }
        updatePatientCount();
        updateLastUpdated();
    }
    
    private void addSamplePatients() {
        patientList.add(new Patient("PAT001", "Alice Thompson", 80, "F", "Hypertension", false));
        patientList.add(new Patient("PAT002", "George Williams", 85, "M", "Diabetes", false));
        patientList.add(new Patient("PAT003", "Margaret Jones", 86, "F", "Arthritis", false));
        patientList.add(new Patient("PAT004", "Henry Brown", 83, "M", "Heart Disease", true));
        LOGGER.info("Added " + patientList.size() + " sample patients");
    }
    
    private void displayPatientDetails(Patient patient) {
        if (patient == null) return;
        
        patientIdField.setText(patient.getId());
        
        // Split name
        String[] nameParts = patient.getName().split(" ", 2);
        firstNameField.setText(nameParts[0]);
        lastNameField.setText(nameParts.length > 1 ? nameParts[1] : "");
        
        // Set gender
        if (patient.getGender().equals("M")) {
            maleRadio.setSelected(true);
        } else {
            femaleRadio.setSelected(true);
        }
        
        // Set other fields
        medicalConditionArea.setText(patient.getMedicalCondition());
        needsIsolationCheckbox.setSelected(patient.needsIsolation());
        currentBedLabel.setText(patient.getCurrentBedId() != null ? 
            patient.getCurrentBedId() : "Not Assigned");
        
        if (patient.getEmergencyContact() != null) {
            emergencyContactField.setText(patient.getEmergencyContact());
        }
        if (patient.getEmergencyPhone() != null) {
            emergencyPhoneField.setText(patient.getEmergencyPhone());
        }
        
        // Update button states based on role
        if (dischargeButton != null && hasEditAccess) {
            dischargeButton.setDisable(patient.isDischarged() || "NURSE".equals(userRole) || "RECEPTIONIST".equals(userRole));
        }
        if (saveButton != null) {
            saveButton.setDisable(true);
        }
        if (cancelButton != null) {
            cancelButton.setDisable(true);
        }
    }
    
    @FXML
    private void showAddPatientDialog() {
        // Check role permissions
        if ("DOCTOR".equals(userRole) || "NURSE".equals(userRole)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", 
                "You do not have permission to admit new patients");
            return;
        }
        
        LOGGER.info("showAddPatientDialog called by " + userRole);
        
        try {
            // Create admission dialog
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Admit New Patient");
            dialog.setHeaderText("Enter Patient Information");
            
            // Create form grid
            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new Insets(20, 150, 10, 10));
            
            // Create form fields
            TextField nameField = new TextField();
            nameField.setPromptText("Full Name (Required)");
            
            TextField ageField = new TextField("65");
            ageField.setPromptText("Age");
            
            ComboBox<String> genderCombo = new ComboBox<>();
            genderCombo.setItems(FXCollections.observableArrayList("M", "F"));
            genderCombo.setValue("M");
            
            TextArea conditionArea = new TextArea();
            conditionArea.setPromptText("Medical Condition");
            conditionArea.setPrefRowCount(3);
            
            CheckBox isolationCheck = new CheckBox("Needs Isolation");
            
            TextField phoneField = new TextField();
            phoneField.setPromptText("Phone Number");
            
            TextField emergencyNameField = new TextField();
            emergencyNameField.setPromptText("Emergency Contact Name");
            
            TextField emergencyPhoneField = new TextField();
            emergencyPhoneField.setPromptText("Emergency Contact Phone");
            
            // Add to grid
            grid.add(new Label("Name:*"), 0, 0);
            grid.add(nameField, 1, 0);
            grid.add(new Label("Age:"), 0, 1);
            grid.add(ageField, 1, 1);
            grid.add(new Label("Gender:"), 0, 2);
            grid.add(genderCombo, 1, 2);
            grid.add(new Label("Phone:"), 0, 3);
            grid.add(phoneField, 1, 3);
            grid.add(new Label("Emergency Contact:"), 0, 4);
            grid.add(emergencyNameField, 1, 4);
            grid.add(new Label("Emergency Phone:"), 0, 5);
            grid.add(emergencyPhoneField, 1, 5);
            grid.add(new Label("Condition:"), 0, 6);
            grid.add(conditionArea, 1, 6);
            grid.add(isolationCheck, 1, 7);
            
            dialog.getDialogPane().setContent(grid);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            
            // Disable OK button initially
            Node okButton = dialog.getDialogPane().lookupButton(ButtonType.OK);
            okButton.setDisable(true);
            
            // Enable OK button when name is entered
            nameField.textProperty().addListener((obs, old, text) -> {
                okButton.setDisable(text.trim().isEmpty());
            });
            
            // Handle result
            Optional<ButtonType> result = dialog.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                // Validate input
                String name = nameField.getText().trim();
                if (name.isEmpty()) {
                    showAlert(Alert.AlertType.ERROR, "Validation Error", "Name is required");
                    return;
                }
                
                int age;
                try {
                    age = Integer.parseInt(ageField.getText());
                    if (age < 0 || age > 150) {
                        throw new NumberFormatException();
                    }
                } catch (NumberFormatException e) {
                    showAlert(Alert.AlertType.ERROR, "Validation Error", 
                        "Please enter a valid age between 0 and 150");
                    return;
                }
                
                // Generate unique patient ID
                String patientId = "PAT" + System.currentTimeMillis() % 100000;
                
                // Create patient
                Patient patient = new Patient(
                    patientId,
                    name,
                    age,
                    genderCombo.getValue(),
                    conditionArea.getText().trim().isEmpty() ? "General checkup" : conditionArea.getText(),
                    isolationCheck.isSelected()
                );
                
                // Set emergency contact if provided
                if (!emergencyNameField.getText().trim().isEmpty()) {
                    patient.setEmergencyContact(
                        emergencyNameField.getText().trim(),
                        emergencyPhoneField.getText().trim()
                    );
                }
                
                // Save to database
                boolean savedSuccessfully = savePatientToDatabase(patient);
                
                if (savedSuccessfully) {
                    // Add to list only if saved to database
                    patientList.add(patient);
                    updatePatientCount();
                    patientTable.refresh();
                    
                    showAlert(Alert.AlertType.INFORMATION, "Success", 
                        "Patient " + name + " (ID: " + patientId + ") admitted successfully!");
                    
                    LOGGER.info("Patient added successfully by " + userRole + ": " + patientId);
                }
            }
            
        } catch (Exception e) {
            LOGGER.severe("Error in showAddPatientDialog: " + e.getMessage());
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Error", 
                "Failed to admit patient: " + e.getMessage());
        }
    }
    
    private boolean savePatientToDatabase(Patient patient) {
        try {
            if (patientDAO != null) {
                boolean saved = patientDAO.addPatient(patient);
                if (saved) {
                    LOGGER.info("Patient saved to database: " + patient.getId());
                    
                    // Verify by querying back
                    Patient verify = patientDAO.getById(patient.getId());
                    if (verify != null) {
                        LOGGER.info("Verified: Patient exists in database");
                        return true;
                    } else {
                        LOGGER.warning("Warning: Could not verify patient in database");
                        return false;
                    }
                }
            } else {
                throw new SQLException("PatientDAO is null");
            }
        } catch (SQLException e) {
            LOGGER.severe("SQL Error: " + e.getMessage());
            e.printStackTrace();
            
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Database Error");
            alert.setHeaderText("Failed to save patient");
            alert.setContentText("SQL Error: " + e.getMessage());
            alert.showAndWait();
            
            return false;
        }
        return false;
    }
    
    @FXML
    private void searchPatients() {
        filterPatients();
    }
    
    private void filterPatients() {
        String searchText = searchField != null ? searchField.getText().toLowerCase() : "";
        String wardFilter = filterComboBox != null ? filterComboBox.getValue() : "All Wards";
        
        loadPatientsFromDatabase(); // Reload to get fresh data
        
        if (!searchText.isEmpty() || !wardFilter.equals("All Wards")) {
            ObservableList<Patient> filteredList = FXCollections.observableArrayList();
            
            for (Patient patient : patientList) {
                boolean matchesSearch = searchText.isEmpty() || 
                    patient.getName().toLowerCase().contains(searchText) ||
                    patient.getId().toLowerCase().contains(searchText);
                
                boolean matchesWard = wardFilter.equals("All Wards");
                if (!matchesWard) {
                    if (wardFilter.equals("Unassigned")) {
                        matchesWard = patient.getCurrentBedId() == null;
                    } else {
                        String bedId = patient.getCurrentBedId();
                        if (bedId != null) {
                            matchesWard = (wardFilter.equals("Ward 1") && bedId.startsWith("W1")) ||
                                        (wardFilter.equals("Ward 2") && bedId.startsWith("W2"));
                        }
                    }
                }
                
                if (matchesSearch && matchesWard) {
                    filteredList.add(patient);
                }
            }
            
            patientList.clear();
            patientList.addAll(filteredList);
        }
        
        updatePatientCount();
    }
   
    @FXML
    private void assignBed() {
        // Check role permissions
        if ("DOCTOR".equals(userRole)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", 
                "Doctors cannot assign beds to patients");
            return;
        }
        
        if (selectedPatient == null || bedComboBox.getValue() == null) {
            showAlert(Alert.AlertType.WARNING, "Selection Required", 
                "Please select a patient and bed");
            return;
        }
        
        try {
            String newBedId = bedComboBox.getValue();
            String roomId = newBedId.split("-")[0]; // Extract room ID (e.g., "R1")
            String wardId = (roomId.matches("R[1-6]")) ? "W1" : "W2";
            
            Connection conn = DatabaseConnection.getInstance().getConnection();
            
            // First, ensure the ward exists with ALL required fields
            PreparedStatement checkWard = conn.prepareStatement(
                "SELECT ward_id FROM wards WHERE ward_id = ?"
            );
            checkWard.setString(1, wardId);
            ResultSet wardRs = checkWard.executeQuery();
            
            if (!wardRs.next()) {
                // Ward doesn't exist, create it with total_rooms field
                PreparedStatement insertWard = conn.prepareStatement(
                    "INSERT INTO wards (ward_id, ward_name, total_rooms) VALUES (?, ?, ?)"
                );
                insertWard.setString(1, wardId);
                insertWard.setString(2, wardId.equals("W1") ? "Ward 1" : "Ward 2");
                insertWard.setInt(3, 6); // Each ward has 6 rooms
                insertWard.executeUpdate();
                
                LOGGER.info("Created ward: " + wardId);
            }
            
            // Continue with room creation...
            PreparedStatement checkRoom = conn.prepareStatement(
                "SELECT room_id FROM rooms WHERE room_id = ?"
            );
            checkRoom.setString(1, roomId);
            ResultSet roomRs = checkRoom.executeQuery();
            
            if (!roomRs.next()) {
                String roomNumber = roomId.substring(1);
                boolean isIsolation = roomId.equals("R6") || roomId.equals("R12");
                int bedCount = isIsolation ? 1 : 3;
                
                PreparedStatement insertRoom = conn.prepareStatement(
                    "INSERT INTO rooms (room_id, ward_id, room_number, bed_count, is_isolation) VALUES (?, ?, ?, ?, ?)"
                );
                insertRoom.setString(1, roomId);
                insertRoom.setString(2, wardId);
                insertRoom.setString(3, roomNumber);
                insertRoom.setInt(4, bedCount);
                insertRoom.setInt(5, isIsolation ? 1 : 0);
                insertRoom.executeUpdate();
                
                LOGGER.info("Created room: " + roomId);
            }
            
            // Check if bed exists
            PreparedStatement checkBed = conn.prepareStatement(
                "SELECT bed_id FROM beds WHERE bed_id = ?"
            );
            checkBed.setString(1, newBedId);
            ResultSet rs = checkBed.executeQuery();
            
            if (!rs.next()) {
                String bedNumStr = newBedId.substring(newBedId.lastIndexOf("B") + 1);
                int bedNumber = Integer.parseInt(bedNumStr);
                
                PreparedStatement insertBed = conn.prepareStatement(
                    "INSERT INTO beds (bed_id, room_id, bed_number, is_occupied) VALUES (?, ?, ?, 0)"
                );
                insertBed.setString(1, newBedId);
                insertBed.setString(2, roomId);
                insertBed.setInt(3, bedNumber);
                insertBed.executeUpdate();
                
                LOGGER.info("Created new bed: " + newBedId);
            }
            
            // Update bed as occupied
            PreparedStatement updateBed = conn.prepareStatement(
                "UPDATE beds SET is_occupied = 1 WHERE bed_id = ?"
            );
            updateBed.setString(1, newBedId);
            updateBed.executeUpdate();
            
            // Update patient with bed assignment
            selectedPatient.setCurrentBedId(newBedId);
            if (patientDAO != null) {
                patientDAO.updatePatient(selectedPatient);
            }
            
            currentBedLabel.setText(newBedId);
            patientTable.refresh();
            
            showAlert(Alert.AlertType.INFORMATION, "Success", 
                "Bed " + newBedId + " assigned successfully by " + userRole);
            
        } catch (Exception e) {
            LOGGER.severe("Error assigning bed: " + e.getMessage());
            showAlert(Alert.AlertType.ERROR, "Error", 
                "Failed to assign bed: " + e.getMessage());
        }
    }
   
    @FXML
    private void savePatient() {
        // Check role permissions
        if ("DOCTOR".equals(userRole)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", 
                "Doctors cannot edit patient information");
            return;
        }
        
        if (selectedPatient == null) return;
        
        try {
            // Update patient object
            String name = firstNameField.getText() + " " + lastNameField.getText();
            selectedPatient.setName(name.trim());
            selectedPatient.setGender(maleRadio.isSelected() ? "M" : "F");
            selectedPatient.setMedicalCondition(medicalConditionArea.getText());
            selectedPatient.setNeedsIsolation(needsIsolationCheckbox.isSelected());
            
            if (!emergencyContactField.getText().trim().isEmpty()) {
                selectedPatient.setEmergencyContact(
                    emergencyContactField.getText(),
                    emergencyPhoneField.getText()
                );
            }
            
            // Save to database
            if (patientDAO != null) {
                patientDAO.updatePatient(selectedPatient);
            }
            
            // Update UI
            patientTable.refresh();
            statusMessageLabel.setText("Patient details saved successfully by " + userRole);
            
            isEditing = false;
            enableFormEditing(false);
            
            LOGGER.info("Patient updated by " + userRole + ": " + selectedPatient.getId());
            
        } catch (Exception e) {
            LOGGER.severe("Error saving patient: " + e.getMessage());
            showAlert(Alert.AlertType.ERROR, "Save Error", 
                "Failed to save patient: " + e.getMessage());
        }
    }
    
    @FXML
    private void cancelEdit() {
        isEditing = false;
        isAddingNew = false;
        enableFormEditing(false);
        
        if (selectedPatient != null) {
            displayPatientDetails(selectedPatient);
        }
    }
    
    @FXML
    private void dischargePatient() {
        // Check role permissions - only Admin/Manager can discharge
        if (!"ADMIN".equals(userRole) && !"MANAGER".equals(userRole)) {
            showAlert(Alert.AlertType.WARNING, "Access Denied", 
                "Only administrators can discharge patients");
            return;
        }
        
        if (selectedPatient == null || selectedPatient.isDischarged()) {
            return;
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Discharge");
        confirm.setHeaderText("Discharge Patient");
        confirm.setContentText("Are you sure you want to discharge " + 
            selectedPatient.getName() + "?");
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    // Discharge in database
                    if (patientDAO != null) {
                        patientDAO.dischargePatient(selectedPatient.getId());
                    }
                    
                    // Update local object
                    selectedPatient.discharge();
                    
                    // Update UI
                    patientTable.refresh();
                    dischargeButton.setDisable(true);
                    
                    showAlert(Alert.AlertType.INFORMATION, "Success", 
                        "Patient discharged successfully by " + userRole);
                    
                    LOGGER.info("Patient discharged by " + userRole + ": " + selectedPatient.getId());
                    
                } catch (Exception e) {
                    LOGGER.severe("Error discharging patient: " + e.getMessage());
                    showAlert(Alert.AlertType.ERROR, "Error", 
                        "Failed to discharge patient: " + e.getMessage());
                }
            }
        });
    }
    
    @FXML
    private void backToDashboard() {
        // Implementation depends on your navigation system
        LOGGER.info("Back to dashboard clicked by " + userRole);
    }
    
    private void enableFormEditing(boolean enable) {
        if (!hasEditAccess) {
            // If no edit access, keep everything disabled
            makeFieldsReadOnly();
            return;
        }
        
        firstNameField.setEditable(enable);
        lastNameField.setEditable(enable);
        if (dobPicker != null) dobPicker.setDisable(!enable);
        maleRadio.setDisable(!enable);
        femaleRadio.setDisable(!enable);
        if (medicareField != null) medicareField.setEditable(enable);
        if (phoneField != null) phoneField.setEditable(enable);
        emergencyContactField.setEditable(enable);
        emergencyPhoneField.setEditable(enable);
        medicalConditionArea.setEditable(enable);
        needsIsolationCheckbox.setDisable(!enable);
        
        saveButton.setDisable(!enable);
        cancelButton.setDisable(!enable);
    }
    
    private void updatePatientCount() {
        if (patientCountLabel != null) {
            long activeCount = patientList.stream()
                .filter(p -> !p.isDischarged())
                .count();
            patientCountLabel.setText("Total Patients: " + patientList.size() + 
                " (Active: " + activeCount + ")");
        }
    }
    
    private void updateLastUpdated() {
        if (lastUpdatedLabel != null) {
            lastUpdatedLabel.setText("Last updated: " + new Date());
        }
    }
    
    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    private void testDatabaseConnection() {
        try {
            Connection conn = DatabaseConnection.getInstance().getConnection();
            if (conn != null && !conn.isClosed()) {
                LOGGER.info("Database connection test: SUCCESS");
                
                // Check if patients table exists
                DatabaseMetaData meta = conn.getMetaData();
                ResultSet tables = meta.getTables(null, null, "patients", null);
                if (tables.next()) {
                    LOGGER.info("Patients table exists");
                } else {
                    LOGGER.warning("Patients table does not exist!");
                }
            } else {
                LOGGER.warning("Database connection test: FAILED - Connection is null or closed");
            }
        } catch (Exception e) {
            LOGGER.severe("Database connection test failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}