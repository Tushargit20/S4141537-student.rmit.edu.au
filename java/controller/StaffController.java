package com.rmit.healthcare.controller;

import com.rmit.healthcare.model.*;
import com.rmit.healthcare.service.*;
import com.rmit.healthcare.dao.*;
import com.rmit.healthcare.util.SessionManager;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;

import java.net.URL;
import java.sql.SQLException;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.logging.Logger;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * Controller for staff management interface with complete functionality.
 */
public class StaffController implements Initializable {
    private static final Logger LOGGER = Logger.getLogger(StaffController.class.getName());
    
    // Constants for shift times
    private static final LocalTime MORNING_START = LocalTime.of(8, 0);
    private static final LocalTime MORNING_END = LocalTime.of(16, 0);
    private static final LocalTime AFTERNOON_START = LocalTime.of(14, 0);
    private static final LocalTime AFTERNOON_END = LocalTime.of(22, 0);
    private static final LocalTime DOCTOR_HOUR_START = LocalTime.of(10, 0);
    private static final LocalTime DOCTOR_HOUR_END = LocalTime.of(11, 0);
    
    // FXML Components - Staff Table
    @FXML private TableView<Staff> staffTable;
    @FXML private TableColumn<Staff, String> staffIdColumn;
    @FXML private TableColumn<Staff, String> staffNameColumn;
    @FXML private TableColumn<Staff, String> staffRoleColumn;
    @FXML private TableColumn<Staff, String> staffUsernameColumn;
    @FXML private TableColumn<Staff, String> staffDepartmentColumn;
    @FXML private TableColumn<Staff, String> staffStatusColumn;
    
    // FXML Components - Shift Table
    @FXML private TableView<Shift> shiftTable;
    @FXML private TableColumn<Shift, String> shiftDayColumn;
    @FXML private TableColumn<Shift, String> shiftStartColumn;
    @FXML private TableColumn<Shift, String> shiftEndColumn;
    @FXML private TableColumn<Shift, String> shiftTypeColumn;
    @FXML private TableColumn<Shift, String> shiftHoursColumn;
    
    // Buttons
    @FXML private Button addStaffButton;
    @FXML private Button editStaffButton;
    @FXML private Button deleteStaffButton;
    @FXML private Button resetPasswordButton;
    @FXML private Button addShiftButton;
    @FXML private Button removeShiftButton;
    @FXML private Button generateShiftsButton;
    @FXML private Button checkComplianceButton;
    
    // Search and Filter
    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilterCombo;
    @FXML private ComboBox<String> statusFilterCombo;
    
    // Staff Details Panel
    @FXML private VBox staffDetailsPanel;
    @FXML private Label detailsNameLabel;
    @FXML private Label detailsIdLabel;
    @FXML private Label detailsRoleLabel;
    @FXML private Label detailsUsernameLabel;
    @FXML private Label detailsDepartmentLabel;
    @FXML private Label detailsAgeLabel;
    @FXML private Label detailsGenderLabel;
    @FXML private Label detailsStatusLabel;
    @FXML private Label detailsWeeklyHoursLabel;
    
    // Shift Schedule View (optional - may not be in FXML)
    @FXML private GridPane weekScheduleGrid;
    
    // Data
    private ObservableList<Staff> staffList;
    private ObservableList<Shift> shiftList;
    private Staff selectedStaff;
    
    // Services and DAOs
    private StaffDAO staffDAO;
    private ShiftDAO shiftDAO;
    private ShiftManagementService shiftService;
    private Staff currentUser;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        try {
            System.out.println("=== INITIALIZING STAFF CONTROLLER ===");
            
            // Initialize DAOs
            staffDAO = new StaffDAO();
            shiftDAO = new ShiftDAO();
            shiftService = ShiftManagementService.getInstance();
            
            // Ensure we have a Manager user for testing
            currentUser = SessionManager.getInstance().getCurrentStaff();
            if (currentUser == null) {
                Manager defaultManager = new Manager("MGR001", "Admin Manager", 45, "M", "admin", "admin123");
                defaultManager.setDepartment("Administration");
                SessionManager.getInstance().setCurrentStaff(defaultManager);
                currentUser = defaultManager;
                System.out.println("Created default Manager for Staff Management");
            }
            System.out.println("Current user: " + currentUser.getName() + " (" + currentUser.getRole() + ")");
            
            // Setup components
            setupTables();
            setupFiltersWithQuickButtons();  // Enhanced setup with visible buttons
            loadStaffData();
            setupWeeklyScheduleView();
            
            // Enable all buttons for Manager
            enableManagerButtons();
            
            // Add some sample staff if database is empty
            addSampleDataIfEmpty();
            
            LOGGER.info("StaffController initialized successfully");
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error initializing StaffController", e);
            showAlert(Alert.AlertType.ERROR, "Initialization Error", 
                "Failed to initialize Staff Management: " + e.getMessage());
        }
    }
    
    private void setupFiltersWithQuickButtons() {
        // Setup role filter
        if (roleFilterCombo != null) {
            roleFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "DOCTOR", "NURSE", "MANAGER"
            ));
            roleFilterCombo.setValue("All");
            roleFilterCombo.setOnAction(e -> applyFilters());
        }
        
        // Setup status filter
        if (statusFilterCombo != null) {
            statusFilterCombo.setItems(FXCollections.observableArrayList(
                "All", "Active", "Inactive"
            ));
            statusFilterCombo.setValue("Active");
            statusFilterCombo.setOnAction(e -> applyFilters());
        }
        
        // Setup search field
        if (searchField != null) {
            searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilters());
            
            // ADD VISIBLE QUICK ACTION BUTTONS TO THE TOP TOOLBAR
            HBox parent = (HBox) searchField.getParent();
            if (parent != null) {
                // Create a separator
                Separator separator = new Separator();
                separator.setOrientation(javafx.geometry.Orientation.VERTICAL);
                
                // Create Quick Add Staff button
                Button quickAddStaff = new Button("➕ Add Staff");
                quickAddStaff.setStyle(
                    "-fx-background-color: #27ae60; " +
                    "-fx-text-fill: white; " +
                    "-fx-font-weight: bold; " +
                    "-fx-padding: 5px 10px;"
                );
                quickAddStaff.setOnAction(e -> addStaff());
                
                // Create Quick Add Shift button
                Button quickAddShift = new Button("📅 Assign Shift");
                quickAddShift.setStyle(
                    "-fx-background-color: #3498db; " +
                    "-fx-text-fill: white; " +
                    "-fx-font-weight: bold; " +
                    "-fx-padding: 5px 10px;"
                );
                quickAddShift.setOnAction(e -> {
                    if (selectedStaff == null) {
                        showAlert(Alert.AlertType.WARNING, "No Selection", 
                            "Please select a staff member first");
                    } else {
                        addShift();
                    }
                });
                
                // Create Check Compliance button
                Button quickCompliance = new Button("✓ Check Compliance");
                quickCompliance.setStyle(
                    "-fx-background-color: #9b59b6; " +
                    "-fx-text-fill: white; " +
                    "-fx-font-weight: bold; " +
                    "-fx-padding: 5px 10px;"
                );
                quickCompliance.setOnAction(e -> checkCompliance());
                
                // Add spacing and buttons
                Region spacer = new Region();
                spacer.setMinWidth(20);
                parent.getChildren().addAll(spacer, separator, 
                    quickAddStaff, quickAddShift, quickCompliance);
                
                System.out.println("Quick action buttons added to toolbar!");
            }
        }
    }
    
    private void setupTables() {
        // Initialize lists first
        staffList = FXCollections.observableArrayList();
        shiftList = FXCollections.observableArrayList();
        
        // Setup staff table columns
        if (staffTable != null) {
            staffIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
            staffNameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
            staffRoleColumn.setCellValueFactory(new PropertyValueFactory<>("role"));
            staffUsernameColumn.setCellValueFactory(new PropertyValueFactory<>("username"));
            
            staffDepartmentColumn.setCellValueFactory(cellData -> {
                Staff staff = cellData.getValue();
                String dept = "";
                if (staff instanceof Doctor) {
                    dept = ((Doctor) staff).getSpecialization();
                } else if (staff instanceof Nurse) {
                    dept = ((Nurse) staff).getDepartment();
                } else if (staff instanceof Manager) {
                    dept = ((Manager) staff).getDepartment();
                }
                return new SimpleStringProperty(dept);
            });
            
            staffStatusColumn.setCellValueFactory(cellData -> 
                new SimpleStringProperty(cellData.getValue().isActive() ? "Active" : "Inactive"));
            
            // Add selection listener
            staffTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> {
                    selectedStaff = newValue;
                    if (newValue != null) {
                        showStaffDetails(newValue);
                        loadStaffShifts(newValue.getId());
                        updateButtonStates();
                    }
                }
            );
            
            staffTable.setItems(staffList);
        }
        
        // Setup shift table columns
        if (shiftTable != null) {
            shiftDayColumn.setCellValueFactory(cellData -> 
                new SimpleStringProperty(cellData.getValue().getDayOfWeek().toString()));
            
            shiftStartColumn.setCellValueFactory(cellData -> 
                new SimpleStringProperty(cellData.getValue().getStartTime().format(
                    DateTimeFormatter.ofPattern("HH:mm"))));
            
            shiftEndColumn.setCellValueFactory(cellData -> 
                new SimpleStringProperty(cellData.getValue().getEndTime().format(
                    DateTimeFormatter.ofPattern("HH:mm"))));
            
            shiftTypeColumn.setCellValueFactory(cellData -> 
                new SimpleStringProperty(cellData.getValue().getShiftType()));
            
            shiftHoursColumn.setCellValueFactory(cellData -> 
                new SimpleStringProperty(String.format("%.1f hrs", 
                    cellData.getValue().getShiftHours())));
            
            shiftTable.setItems(shiftList);
        }
    }
    
    private void addSampleDataIfEmpty() {
        try {
            List<Staff> existingStaff = staffDAO.getAllStaff();
            if (existingStaff.isEmpty()) {
                System.out.println("Database is empty, adding sample staff...");
                
                // Add sample doctor
                Doctor sampleDoctor = new Doctor(
                    "D001", "Dr. Smith", 45, "M", 
                    "drsmith", "doctor123", 
                    "Cardiology", "LIC12345"
                );
                staffDAO.addStaff(sampleDoctor);
                
                // Add sample nurses
                Nurse nurse1 = new Nurse(
                    "N001", "Nurse Johnson", 32, "F",
                    "njohnson", "nurse123",
                    "Emergency"
                );
                staffDAO.addStaff(nurse1);
                
                Nurse nurse2 = new Nurse(
                    "N002", "Nurse Williams", 28, "F",
                    "nwilliams", "nurse456",
                    "Pediatrics"
                );
                staffDAO.addStaff(nurse2);
                
                System.out.println("Sample staff added successfully!");
                loadStaffData(); // Reload to show the new data
            }
        } catch (Exception e) {
            System.err.println("Failed to add sample data: " + e.getMessage());
        }
    }
    
    private void enableManagerButtons() {
        // Force enable all buttons for testing
        if (addStaffButton != null) addStaffButton.setDisable(false);
        if (editStaffButton != null) editStaffButton.setDisable(false);
        if (deleteStaffButton != null) deleteStaffButton.setDisable(false);
        if (resetPasswordButton != null) resetPasswordButton.setDisable(false);
        if (addShiftButton != null) addShiftButton.setDisable(false);
        if (removeShiftButton != null) removeShiftButton.setDisable(false);
        if (generateShiftsButton != null) generateShiftsButton.setDisable(false);
        if (checkComplianceButton != null) checkComplianceButton.setDisable(false);
    }
    
    private void loadStaffData() {
        try {
            List<Staff> staff = staffDAO.getAllStaff();
            staffList.clear();
            staffList.addAll(staff);
            LOGGER.info("Loaded " + staff.size() + " staff members");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error loading staff", e);
            showAlert(Alert.AlertType.ERROR, "Database Error", 
                "Failed to load staff: " + e.getMessage());
        }
    }
    
    @FXML
    private void applyFilters() {
        try {
            List<Staff> allStaff = staffDAO.getAllStaff();
            List<Staff> filtered = new ArrayList<>();
            
            String roleFilter = roleFilterCombo != null ? roleFilterCombo.getValue() : "All";
            String statusFilter = statusFilterCombo != null ? statusFilterCombo.getValue() : "Active";
            String searchText = searchField != null ? searchField.getText().toLowerCase() : "";
            
            for (Staff staff : allStaff) {
                // Apply role filter
                if (!roleFilter.equals("All") && !staff.getRole().equals(roleFilter)) {
                    continue;
                }
                
                // Apply status filter
                if (statusFilter.equals("Active") && !staff.isActive()) {
                    continue;
                }
                if (statusFilter.equals("Inactive") && staff.isActive()) {
                    continue;
                }
                
                // Apply search filter
                if (!searchText.isEmpty()) {
                    if (!staff.getName().toLowerCase().contains(searchText) &&
                        !staff.getUsername().toLowerCase().contains(searchText) &&
                        !staff.getId().toLowerCase().contains(searchText)) {
                        continue;
                    }
                }
                
                filtered.add(staff);
            }
            
            staffList.clear();
            staffList.addAll(filtered);
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error applying filters", e);
        }
    }
    
    private void showStaffDetails(Staff staff) {
        if (staffDetailsPanel == null || staff == null) {
            if (staffDetailsPanel != null) {
                staffDetailsPanel.setVisible(false);
            }
            return;
        }
        
        staffDetailsPanel.setVisible(true);
        
        if (detailsNameLabel != null) detailsNameLabel.setText(staff.getName());
        if (detailsIdLabel != null) detailsIdLabel.setText("ID: " + staff.getId());
        if (detailsRoleLabel != null) detailsRoleLabel.setText("Role: " + staff.getRole());
        if (detailsUsernameLabel != null) detailsUsernameLabel.setText("Username: " + staff.getUsername());
        if (detailsAgeLabel != null) detailsAgeLabel.setText("Age: " + staff.getAge());
        if (detailsGenderLabel != null) detailsGenderLabel.setText("Gender: " + staff.getGender());
        if (detailsStatusLabel != null) detailsStatusLabel.setText("Status: " + (staff.isActive() ? "Active" : "Inactive"));
        
        String dept = "";
        if (staff instanceof Doctor) {
            dept = "Specialization: " + ((Doctor) staff).getSpecialization();
        } else if (staff instanceof Nurse) {
            dept = "Department: " + ((Nurse) staff).getDepartment();
        } else if (staff instanceof Manager) {
            dept = "Department: " + ((Manager) staff).getDepartment();
        }
        if (detailsDepartmentLabel != null) detailsDepartmentLabel.setText(dept);
        
        try {
            double weeklyHours = shiftDAO.getWeeklyHours(staff.getId());
            if (detailsWeeklyHoursLabel != null) {
                detailsWeeklyHoursLabel.setText(String.format("Weekly Hours: %.1f", weeklyHours));
                
                // Color code based on hours
                if (weeklyHours > 56) {
                    detailsWeeklyHoursLabel.setStyle("-fx-text-fill: red;");
                } else if (weeklyHours > 40) {
                    detailsWeeklyHoursLabel.setStyle("-fx-text-fill: orange;");
                } else {
                    detailsWeeklyHoursLabel.setStyle("-fx-text-fill: green;");
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error calculating weekly hours", e);
        }
    }
    
    private void loadStaffShifts(String staffId) {
        if (shiftTable == null) return;
        
        try {
            System.out.println("Loading shifts for staff ID: " + staffId);
            List<Shift> shifts = shiftDAO.getShiftsByStaffId(staffId);
            System.out.println("Found " + shifts.size() + " shifts");
            
            // Clear and reload the shift list
            shiftList.clear();
            shiftList.addAll(shifts);
            
            // Force table refresh
            shiftTable.refresh();
            
            // Debug: Print shift details
            for (Shift shift : shifts) {
                System.out.println("Shift: " + shift.getDayOfWeek() + " " + 
                    shift.getStartTime() + "-" + shift.getEndTime() + " (" + 
                    shift.getShiftType() + ")");
            }
            
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error loading shifts", e);
            e.printStackTrace();
        }
    }

    
    @FXML
    private void addStaff() {
        System.out.println("Opening Add Staff dialog...");
        
        try {
            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.setTitle("Add New Staff Member");
            dialog.setHeaderText("Enter Staff Information");
            
            GridPane grid = new GridPane();
            grid.setHgap(10);
            grid.setVgap(10);
            grid.setPadding(new Insets(20, 150, 10, 10));
            
            // Create form fields
            TextField idField = new TextField();
            idField.setPromptText("e.g., D002, N003");
            
            TextField nameField = new TextField();
            nameField.setPromptText("Full Name");
            
            TextField ageField = new TextField("30");
            
            ComboBox<String> genderCombo = new ComboBox<>();
            genderCombo.getItems().addAll("M", "F");
            genderCombo.setValue("M");
            
            ComboBox<String> roleCombo = new ComboBox<>();
            roleCombo.getItems().addAll("DOCTOR", "NURSE", "MANAGER");
            roleCombo.setValue("DOCTOR");
            
            TextField usernameField = new TextField();
            usernameField.setPromptText("Login username");
            
            PasswordField passwordField = new PasswordField();
            passwordField.setPromptText("Password (min 6 chars)");
            passwordField.setText("password123");
            
            TextField departmentField = new TextField();
            departmentField.setPromptText("Department/Specialization");
            
            TextField licenseField = new TextField();
            licenseField.setPromptText("License Number");
            
            // Show/hide license field based on role
            roleCombo.setOnAction(e -> {
                boolean isDoctor = "DOCTOR".equals(roleCombo.getValue());
                licenseField.setVisible(isDoctor);
                licenseField.setManaged(isDoctor);
                departmentField.setPromptText(isDoctor ? "Specialization" : "Department");
            });
            
            // Layout the form
            int row = 0;
            grid.add(new Label("Staff ID:"), 0, row);
            grid.add(idField, 1, row++);
            
            grid.add(new Label("Name:"), 0, row);
            grid.add(nameField, 1, row++);
            
            grid.add(new Label("Age:"), 0, row);
            grid.add(ageField, 1, row++);
            
            grid.add(new Label("Gender:"), 0, row);
            grid.add(genderCombo, 1, row++);
            
            grid.add(new Label("Role:"), 0, row);
            grid.add(roleCombo, 1, row++);
            
            grid.add(new Label("Username:"), 0, row);
            grid.add(usernameField, 1, row++);
            
            grid.add(new Label("Password:"), 0, row);
            grid.add(passwordField, 1, row++);
            
            grid.add(new Label("Department:"), 0, row);
            grid.add(departmentField, 1, row++);
            
            grid.add(new Label("License Number:"), 0, row);
            grid.add(licenseField, 1, row++);
            
            dialog.getDialogPane().setContent(grid);
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            
            Optional<ButtonType> result = dialog.showAndWait();
            
            if (result.isPresent() && result.get() == ButtonType.OK) {
                // Validate required fields
                if (idField.getText().trim().isEmpty() || 
                    nameField.getText().trim().isEmpty() ||
                    usernameField.getText().trim().isEmpty()) {
                    
                    showAlert(Alert.AlertType.ERROR, "Validation Error", 
                        "Please fill in all required fields (ID, Name, Username)");
                    return;
                }
                
                try {
                    // Check for duplicate ID
                    Staff existingStaff = staffDAO.getById(idField.getText().trim());
                    if (existingStaff != null) {
                        showAlert(Alert.AlertType.ERROR, "Duplicate ID", 
                            "A staff member with this ID already exists!");
                        return;
                    }
                    
                    // Create the appropriate staff object
                    Staff newStaff = null;
                    String role = roleCombo.getValue();
                    int age = Integer.parseInt(ageField.getText().trim());
                    
                    switch (role) {
                        case "DOCTOR":
                            String licenseNumber = licenseField.getText().trim();
                            if (licenseNumber.isEmpty()) {
                                licenseNumber = "LIC" + System.currentTimeMillis();
                            }
                            newStaff = new Doctor(
                                idField.getText().trim(),
                                nameField.getText().trim(),
                                age,
                                genderCombo.getValue(),
                                usernameField.getText().trim(),
                                passwordField.getText(),
                                departmentField.getText().trim(),
                                licenseNumber
                            );
                            break;
                            
                        case "NURSE":
                            newStaff = new Nurse(
                                idField.getText().trim(),
                                nameField.getText().trim(),
                                age,
                                genderCombo.getValue(),
                                usernameField.getText().trim(),
                                passwordField.getText(),
                                departmentField.getText().trim()
                            );
                            break;
                            
                        case "MANAGER":
                            Manager mgr = new Manager(
                                idField.getText().trim(),
                                nameField.getText().trim(),
                                age,
                                genderCombo.getValue(),
                                usernameField.getText().trim(),
                                passwordField.getText()
                            );
                            mgr.setDepartment(departmentField.getText().trim());
                            newStaff = mgr;
                            break;
                    }
                    
                    if (newStaff != null) {
                        boolean success = staffDAO.addStaff(newStaff);
                        
                        if (success) {
                            loadStaffData();
                            showAlert(Alert.AlertType.INFORMATION, "Success", 
                                "Staff member added successfully!");
                        } else {
                            throw new SQLException("Failed to add staff to database");
                        }
                    }
                    
                } catch (NumberFormatException e) {
                    showAlert(Alert.AlertType.ERROR, "Input Error", 
                        "Age must be a valid number");
                } catch (Exception e) {
                    e.printStackTrace();
                    showAlert(Alert.AlertType.ERROR, "Error", 
                        "Failed to add staff: " + e.getMessage());
                }
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Dialog Error", 
                "Failed to create add staff dialog: " + e.getMessage());
        }
    }
    
    @FXML
    private void editStaff() {
        if (selectedStaff == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", 
                "Please select a staff member to edit");
            return;
        }
        
        Dialog<Staff> dialog = new Dialog<>();
        dialog.setTitle("Edit Staff Member");
        dialog.setHeaderText("Edit Details for " + selectedStaff.getName());
        
        // Create a tabbed pane for organization
        TabPane tabPane = new TabPane();
        
        // Basic Info Tab
        Tab basicTab = new Tab("Basic Information");
        basicTab.setClosable(false);
        GridPane basicGrid = new GridPane();
        basicGrid.setHgap(10);
        basicGrid.setVgap(10);
        basicGrid.setPadding(new Insets(20));
        
        TextField nameField = new TextField(selectedStaff.getName());
        TextField ageField = new TextField(String.valueOf(selectedStaff.getAge()));
        ComboBox<String> genderCombo = new ComboBox<>();
        genderCombo.getItems().addAll("M", "F");
        genderCombo.setValue(selectedStaff.getGender());
        
        TextField departmentField = new TextField();
        Label departmentLabel = new Label("Department:");
        
        if (selectedStaff instanceof Doctor) {
            departmentField.setText(((Doctor) selectedStaff).getSpecialization());
            departmentLabel.setText("Specialization:");
        } else if (selectedStaff instanceof Nurse) {
            departmentField.setText(((Nurse) selectedStaff).getDepartment());
        } else if (selectedStaff instanceof Manager) {
            departmentField.setText(((Manager) selectedStaff).getDepartment());
        }
        
        CheckBox activeCheckBox = new CheckBox("Active");
        activeCheckBox.setSelected(selectedStaff.isActive());
        
        basicGrid.add(new Label("Name:"), 0, 0);
        basicGrid.add(nameField, 1, 0);
        basicGrid.add(new Label("Age:"), 0, 1);
        basicGrid.add(ageField, 1, 1);
        basicGrid.add(new Label("Gender:"), 0, 2);
        basicGrid.add(genderCombo, 1, 2);
        basicGrid.add(departmentLabel, 0, 3);
        basicGrid.add(departmentField, 1, 3);
        basicGrid.add(new Label("Status:"), 0, 4);
        basicGrid.add(activeCheckBox, 1, 4);
        
        basicTab.setContent(basicGrid);
        
        // Account Tab (Username & Password)
        Tab accountTab = new Tab("Account Settings");
        accountTab.setClosable(false);
        GridPane accountGrid = new GridPane();
        accountGrid.setHgap(10);
        accountGrid.setVgap(10);
        accountGrid.setPadding(new Insets(20));
        
        TextField usernameField = new TextField(selectedStaff.getUsername());
        usernameField.setDisable(true); // Username usually shouldn't change
        
        CheckBox changePasswordCheck = new CheckBox("Change Password");
        PasswordField newPasswordField = new PasswordField();
        newPasswordField.setPromptText("New Password");
        newPasswordField.setDisable(true);
        
        PasswordField confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Confirm Password");
        confirmPasswordField.setDisable(true);
        
        Button resetPasswordButton = new Button("Reset to Default");
        resetPasswordButton.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
        
        changePasswordCheck.setOnAction(e -> {
            boolean enable = changePasswordCheck.isSelected();
            newPasswordField.setDisable(!enable);
            confirmPasswordField.setDisable(!enable);
            if (!enable) {
                newPasswordField.clear();
                confirmPasswordField.clear();
            }
        });
        
        resetPasswordButton.setOnAction(e -> {
            changePasswordCheck.setSelected(true);
            newPasswordField.setText("temp123");
            confirmPasswordField.setText("temp123");
            newPasswordField.setDisable(false);
            confirmPasswordField.setDisable(false);
            
            Alert info = new Alert(Alert.AlertType.INFORMATION);
            info.setTitle("Password Reset");
            info.setHeaderText("Password will be reset to: temp123");
            info.setContentText("The user will need to change this on next login.");
            info.showAndWait();
        });
        
        accountGrid.add(new Label("Username:"), 0, 0);
        accountGrid.add(usernameField, 1, 0, 2, 1);
        accountGrid.add(new Separator(), 0, 1, 3, 1);
        accountGrid.add(changePasswordCheck, 0, 2, 3, 1);
        accountGrid.add(new Label("New Password:"), 0, 3);
        accountGrid.add(newPasswordField, 1, 3, 2, 1);
        accountGrid.add(new Label("Confirm:"), 0, 4);
        accountGrid.add(confirmPasswordField, 1, 4, 2, 1);
        accountGrid.add(resetPasswordButton, 1, 5);
        
        accountTab.setContent(accountGrid);
        
        tabPane.getTabs().addAll(basicTab, accountTab);
        
        dialog.getDialogPane().setContent(tabPane);
        dialog.getDialogPane().setPrefWidth(500);
        dialog.getDialogPane().setPrefHeight(400);
        
        ButtonType saveButtonType = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);
        
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                try {
                    // Update basic info
                    selectedStaff.setName(nameField.getText().trim());
                    selectedStaff.setAge(Integer.parseInt(ageField.getText()));
                    selectedStaff.setGender(genderCombo.getValue());
                    selectedStaff.setActive(activeCheckBox.isSelected());
                    
                    // Update department/specialization
                    if (selectedStaff instanceof Doctor) {
                        ((Doctor) selectedStaff).setSpecialization(departmentField.getText().trim());
                    } else if (selectedStaff instanceof Nurse) {
                        ((Nurse) selectedStaff).setDepartment(departmentField.getText().trim());
                    } else if (selectedStaff instanceof Manager) {
                        ((Manager) selectedStaff).setDepartment(departmentField.getText().trim());
                    }
                    
                    // Update password if changed
                    if (changePasswordCheck.isSelected()) {
                        String newPass = newPasswordField.getText();
                        String confirmPass = confirmPasswordField.getText();
                        
                        if (!newPass.equals(confirmPass)) {
                            throw new IllegalArgumentException("Passwords do not match!");
                        }
                        
                        if (newPass.length() < 6) {
                            throw new IllegalArgumentException("Password must be at least 6 characters!");
                        }
                        
                        selectedStaff.setPassword(newPass);
                        staffDAO.updateStaffPassword(selectedStaff.getId(), newPass);
                    }
                    
                    // Save to database
                    staffDAO.updateStaff(selectedStaff);
                    
                    // Refresh the display
                    Platform.runLater(() -> {
                        loadStaffData();
                        showStaffDetails(selectedStaff);
                    });
                    
                    showAlert(Alert.AlertType.INFORMATION, "Success", 
                        "Staff member updated successfully!");
                    
                    return selectedStaff;
                    
                } catch (NumberFormatException e) {
                    showAlert(Alert.AlertType.ERROR, "Input Error", 
                        "Age must be a valid number!");
                } catch (IllegalArgumentException e) {
                    showAlert(Alert.AlertType.ERROR, "Validation Error", 
                        e.getMessage());
                } catch (Exception e) {
                    LOGGER.log(Level.SEVERE, "Error updating staff", e);
                    showAlert(Alert.AlertType.ERROR, "Error", 
                        "Failed to update staff: " + e.getMessage());
                }
            }
            return null;
        });
        
        dialog.showAndWait();
    }

    
    @FXML
    private void deleteStaff() {
        if (selectedStaff == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", 
                "Please select a staff member to delete");
            return;
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Deletion");
        confirm.setHeaderText("Delete Staff Member");
        confirm.setContentText("Are you sure you want to deactivate " + selectedStaff.getName() + "?");
        
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                staffDAO.deactivateStaff(selectedStaff.getId());
                loadStaffData();
                showAlert(Alert.AlertType.INFORMATION, "Success", 
                    "Staff member deactivated successfully!");
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "Error deleting staff", e);
                showAlert(Alert.AlertType.ERROR, "Error", 
                    "Failed to delete staff: " + e.getMessage());
            }
        }
    }
    
    @FXML
    private void resetPassword() {
        if (selectedStaff == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", 
                "Please select a staff member to reset password");
            return;
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Reset Password");
        confirm.setHeaderText("Reset Password for " + selectedStaff.getName());
        confirm.setContentText("This will reset the password to: temp123");
        
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                String tempPassword = "temp123";
                selectedStaff.setPassword(tempPassword);
                staffDAO.updateStaffPassword(selectedStaff.getId(), tempPassword);
                
                showAlert(Alert.AlertType.INFORMATION, "Success", 
                    "Password reset to: temp123\n" +
                    "Please inform the staff member to change it.");
                
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error resetting password", e);
                showAlert(Alert.AlertType.ERROR, "Error", 
                    "Failed to reset password: " + e.getMessage());
            }
        }
    }
    
    @FXML
    private void addShift() {
        if (selectedStaff == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", 
                "Please select a staff member to assign shift");
            return;
        }
        
        Dialog<Shift> dialog = new Dialog<>();
        dialog.setTitle("Add Shift");
        dialog.setHeaderText("Add shift for " + selectedStaff.getName());
        
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        
        ComboBox<DayOfWeek> dayCombo = new ComboBox<>();
        dayCombo.setItems(FXCollections.observableArrayList(DayOfWeek.values()));
        dayCombo.setValue(DayOfWeek.MONDAY);
        
        ComboBox<String> shiftTypeCombo = new ComboBox<>();
        TextField startTimeField = new TextField();
        TextField endTimeField = new TextField();
        
        // Configure based on staff type
        if (selectedStaff instanceof Doctor) {
            shiftTypeCombo.setItems(FXCollections.observableArrayList("DOCTOR"));
            shiftTypeCombo.setValue("DOCTOR");
            startTimeField.setText("10:00");
            endTimeField.setText("11:00");
            startTimeField.setEditable(false);
            endTimeField.setEditable(false);
        } else if (selectedStaff instanceof Nurse) {
            shiftTypeCombo.setItems(FXCollections.observableArrayList("MORNING", "AFTERNOON"));
            shiftTypeCombo.setValue("MORNING");
            
            shiftTypeCombo.setOnAction(e -> {
                if ("MORNING".equals(shiftTypeCombo.getValue())) {
                    startTimeField.setText("08:00");
                    endTimeField.setText("16:00");
                } else if ("AFTERNOON".equals(shiftTypeCombo.getValue())) {
                    startTimeField.setText("14:00");
                    endTimeField.setText("22:00");
                }
            });
            
            startTimeField.setText("08:00");
            endTimeField.setText("16:00");
            startTimeField.setEditable(false);
            endTimeField.setEditable(false);
        } else {
            showAlert(Alert.AlertType.WARNING, "Invalid Staff Type", 
                "Only Doctors and Nurses can be assigned shifts");
            return;
        }
        
        grid.add(new Label("Day:"), 0, 0);
        grid.add(dayCombo, 1, 0);
        grid.add(new Label("Shift Type:"), 0, 1);
        grid.add(shiftTypeCombo, 1, 1);
        grid.add(new Label("Start Time:"), 0, 2);
        grid.add(startTimeField, 1, 2);
        grid.add(new Label("End Time:"), 0, 3);
        grid.add(endTimeField, 1, 3);
        
        dialog.getDialogPane().setContent(grid);
        
        ButtonType addButtonType = new ButtonType("Add", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(addButtonType, ButtonType.CANCEL);
        
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == addButtonType) {
                try {
                    LocalTime startTime = LocalTime.parse(startTimeField.getText());
                    LocalTime endTime = LocalTime.parse(endTimeField.getText());
                    
                    // Check 8-hour compliance
                    double existingHours = shiftDAO.getDayHours(selectedStaff.getId(), dayCombo.getValue());
                    double newHours = java.time.Duration.between(startTime, endTime).toMinutes() / 60.0;
                    
                    if (existingHours + newHours > 8) {
                        throw new IllegalStateException(
                            "Cannot exceed 8 hours per day!\n" +
                            "Current: " + existingHours + " hours\n" +
                            "New shift: " + newHours + " hours");
                    }
                    
                    // Check for overlaps
                    if (shiftDAO.hasOverlappingShift(selectedStaff.getId(), dayCombo.getValue(), 
                            startTime, endTime)) {
                        throw new IllegalStateException("Shift overlaps with existing shift!");
                    }
                    
                    // Create the shift
                    Shift shift = new Shift(
                        UUID.randomUUID().toString(),
                        selectedStaff.getId(),
                        dayCombo.getValue(),
                        startTime,
                        endTime,
                        shiftTypeCombo.getValue()
                    );
                    
                    boolean success = shiftDAO.addShift(shift);
                    
                    if (success) {
                        // IMPORTANT: Refresh the shifts display
                        Platform.runLater(() -> {
                            loadStaffShifts(selectedStaff.getId());
                            showStaffDetails(selectedStaff);
                        });
                        
                        showAlert(Alert.AlertType.INFORMATION, "Success", 
                            "Shift added successfully!");
                        
                        return shift;
                    } else {
                        throw new SQLException("Failed to add shift to database");
                    }
                    
                } catch (IllegalStateException e) {
                    showAlert(Alert.AlertType.ERROR, "Compliance Error", e.getMessage());
                } catch (Exception e) {
                    LOGGER.log(Level.SEVERE, "Error adding shift", e);
                    showAlert(Alert.AlertType.ERROR, "Error", 
                        "Failed to add shift: " + e.getMessage());
                }
            }
            return null;
        });
        
        dialog.showAndWait();
    }
    
    @FXML
    private void removeShift() {
        if (shiftTable == null) return;
        
        Shift selectedShift = shiftTable.getSelectionModel().getSelectedItem();
        if (selectedShift == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", 
                "Please select a shift to remove");
            return;
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Removal");
        confirm.setHeaderText("Remove Shift");
        confirm.setContentText("Remove this shift?");
        
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                shiftDAO.removeShift(selectedShift.getShiftId());
                loadStaffShifts(selectedStaff.getId());
                showStaffDetails(selectedStaff);
                
                showAlert(Alert.AlertType.INFORMATION, "Success", 
                    "Shift removed successfully!");
                
            } catch (Exception e) {
                LOGGER.log(Level.SEVERE, "Error removing shift", e);
                showAlert(Alert.AlertType.ERROR, "Error", 
                    "Failed to remove shift: " + e.getMessage());
            }
        }
    }
    
    @FXML
    private void generateShifts() {
        showAlert(Alert.AlertType.INFORMATION, "Coming Soon", 
            "Automatic shift generation will be implemented soon.");
    }
    
    @FXML
    private void checkCompliance() {
        try {
            StringBuilder report = new StringBuilder();
            report.append("SHIFT COMPLIANCE REPORT\n");
            report.append("=".repeat(50)).append("\n\n");
            
            // Check nurse coverage
            report.append("NURSE SHIFT COVERAGE:\n");
            for (DayOfWeek day : DayOfWeek.values()) {
                List<Shift> dayShifts = shiftDAO.getShiftsByDay(day);
                
                long morningNurses = dayShifts.stream()
                    .filter(s -> s.getShiftType().equals("MORNING"))
                    .count();
                long afternoonNurses = dayShifts.stream()
                    .filter(s -> s.getShiftType().equals("AFTERNOON"))
                    .count();
                
                report.append(String.format("  %s: Morning(%d/2) Afternoon(%d/2) %s\n",
                    day, morningNurses, afternoonNurses,
                    (morningNurses >= 2 && afternoonNurses >= 2) ? "✓" : "✗ NEEDS COVERAGE"));
            }
            
            // Check doctor coverage
            report.append("\nDOCTOR HOUR COVERAGE (10am-11am):\n");
            for (DayOfWeek day : DayOfWeek.values()) {
                List<Shift> doctorShifts = shiftDAO.getShiftsByDay(day).stream()
                    .filter(s -> s.getShiftType().equals("DOCTOR"))
                    .collect(Collectors.toList());
                
                report.append(String.format("  %s: %d doctor(s) %s\n",
                    day, doctorShifts.size(), 
                    doctorShifts.size() >= 1 ? "✓" : "✗ NO DOCTOR"));
            }
            
            // Check 8-hour compliance
            report.append("\n8-HOUR DAILY LIMIT COMPLIANCE:\n");
            List<Staff> allStaff = staffDAO.getAllStaff();
            boolean anyViolations = false;
            
            for (Staff staff : allStaff) {
                for (DayOfWeek day : DayOfWeek.values()) {
                    double hours = shiftDAO.getDayHours(staff.getId(), day);
                    if (hours > 8) {
                        report.append(String.format("  ✗ %s on %s: %.1f hours (EXCEEDS 8)\n",
                            staff.getName(), day, hours));
                        anyViolations = true;
                    }
                }
            }
            
            if (!anyViolations) {
                report.append("  ✓ All staff within 8-hour daily limit\n");
            }
            
            // Display report
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Compliance Report");
            alert.setHeaderText("Shift Schedule Compliance Check");
            
            TextArea textArea = new TextArea(report.toString());
            textArea.setEditable(false);
            textArea.setWrapText(true);
            textArea.setPrefRowCount(20);
            textArea.setPrefColumnCount(50);
            
            alert.getDialogPane().setContent(textArea);
            alert.showAndWait();
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error checking compliance", e);
            showAlert(Alert.AlertType.ERROR, "Error", 
                "Failed to check compliance: " + e.getMessage());
        }
    }
    
    private void updateButtonStates() {
        boolean hasSelection = selectedStaff != null;
        
        if (editStaffButton != null) editStaffButton.setDisable(!hasSelection);
        if (deleteStaffButton != null) deleteStaffButton.setDisable(!hasSelection);
        if (resetPasswordButton != null) resetPasswordButton.setDisable(!hasSelection);
        if (addShiftButton != null) addShiftButton.setDisable(!hasSelection);
        
        if (shiftTable != null && removeShiftButton != null) {
            boolean hasShiftSelection = shiftTable.getSelectionModel().getSelectedItem() != null;
            removeShiftButton.setDisable(!hasShiftSelection);
        }
    }
    
    private void setupWeeklyScheduleView() {
        // Optional - implement if weekScheduleGrid exists in FXML
    }
    
    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}