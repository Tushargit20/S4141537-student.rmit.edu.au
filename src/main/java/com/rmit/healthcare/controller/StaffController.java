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
            setupFiltersWithQuickButtons();
            loadStaffData();
            enableManagerButtons();
            addSampleDataIfEmpty();
            
            LOGGER.info("StaffController initialized successfully");
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error initializing StaffController", e);
            showAlert(Alert.AlertType.ERROR, "Initialization Error", 
                "Failed to initialize Staff Management: " + e.getMessage());
        }
    }
    
    private void setupTables() {
        // Initialize lists FIRST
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
                    Manager mgr = (Manager) staff;
                    dept = mgr.getDepartment() != null ? mgr.getDepartment() : "";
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
                        System.out.println("Selected: " + newValue.getName() + " (ID: " + newValue.getId() + ")");
                        showStaffDetails(newValue);
                        loadStaffShifts(newValue.getId());
                        updateButtonStates();
                    } else {
                        // Clear shifts when no staff selected
                        shiftList.clear();
                        if (staffDetailsPanel != null) {
                            staffDetailsPanel.setVisible(false);
                        }
                    }
                }
            );
            
            staffTable.setItems(staffList);
        }
        
        // Setup shift table columns with proper data binding
        if (shiftTable != null) {
            // Day column
            shiftDayColumn.setCellValueFactory(cellData -> {
                String day = cellData.getValue().getDayOfWeek().toString();
                return new SimpleStringProperty(day);
            });
            
            // Start time column
            shiftStartColumn.setCellValueFactory(cellData -> {
                String time = cellData.getValue().getStartTime().format(DateTimeFormatter.ofPattern("HH:mm"));
                return new SimpleStringProperty(time);
            });
            
            // End time column
            shiftEndColumn.setCellValueFactory(cellData -> {
                String time = cellData.getValue().getEndTime().format(DateTimeFormatter.ofPattern("HH:mm"));
                return new SimpleStringProperty(time);
            });
            
            // Type column
            shiftTypeColumn.setCellValueFactory(cellData -> {
                return new SimpleStringProperty(cellData.getValue().getShiftType());
            });
            
            // Hours column
            shiftHoursColumn.setCellValueFactory(cellData -> {
                double hours = cellData.getValue().getShiftHours();
                return new SimpleStringProperty(String.format("%.1f hrs", hours));
            });
            
            // Set the items
            shiftTable.setItems(shiftList);
            
            // Add double-click to edit shift
            shiftTable.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && shiftTable.getSelectionModel().getSelectedItem() != null) {
                    editShift();
                }
            });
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
        
        // Setup search field and add quick buttons
        if (searchField != null) {
            searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilters());
            
            // Add visible quick action buttons
            HBox parent = (HBox) searchField.getParent();
            if (parent != null && parent.getChildren().size() < 8) { // Prevent duplicate adds
                Separator separator = new Separator();
                separator.setOrientation(javafx.geometry.Orientation.VERTICAL);
                
                Button quickAddStaff = new Button("➕ Add Staff");
                quickAddStaff.setStyle(
                    "-fx-background-color: #27ae60; " +
                    "-fx-text-fill: white; " +
                    "-fx-font-weight: bold; " +
                    "-fx-padding: 5px 10px;"
                );
                quickAddStaff.setOnAction(e -> addStaff());
                
                Button quickEditStaff = new Button("✏️ Edit Staff");
                quickEditStaff.setStyle(
                    "-fx-background-color: #f39c12; " +
                    "-fx-text-fill: white; " +
                    "-fx-font-weight: bold; " +
                    "-fx-padding: 5px 10px;"
                );
                quickEditStaff.setOnAction(e -> editStaff());
                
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
                
                Button quickCompliance = new Button("✓ Compliance");
                quickCompliance.setStyle(
                    "-fx-background-color: #9b59b6; " +
                    "-fx-text-fill: white; " +
                    "-fx-font-weight: bold; " +
                    "-fx-padding: 5px 10px;"
                );
                quickCompliance.setOnAction(e -> checkCompliance());
                
                Region spacer = new Region();
                spacer.setMinWidth(20);
                parent.getChildren().addAll(spacer, separator, 
                    quickAddStaff, quickEditStaff, quickAddShift, quickCompliance);
                
                System.out.println("Quick action buttons added!");
            }
        }
    }
    
    private void loadStaffData() {
        try {
            List<Staff> staff = staffDAO.getAllStaff();
            staffList.clear();
            staffList.addAll(staff);
            System.out.println("Loaded " + staff.size() + " staff members");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error loading staff", e);
            showAlert(Alert.AlertType.ERROR, "Database Error", 
                "Failed to load staff: " + e.getMessage());
        }
    }
    
    private void loadStaffShifts(String staffId) {
        try {
            System.out.println("Loading shifts for staff ID: " + staffId);
            
            // Get shifts from database
            List<Shift> shifts = shiftDAO.getShiftsByStaffId(staffId);
            System.out.println("Database returned " + shifts.size() + " shifts");
            
            // Update the ObservableList
            Platform.runLater(() -> {
                shiftList.clear();
                shiftList.addAll(shifts);
                
                // Force table update
                if (shiftTable != null) {
                    shiftTable.refresh();
                }
                
                // Debug output
                for (Shift shift : shifts) {
                    System.out.println("  Shift: " + shift.getDayOfWeek() + " " + 
                        shift.getStartTime() + "-" + shift.getEndTime() + 
                        " Type: " + shift.getShiftType());
                }
            });
            
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error loading shifts", e);
            e.printStackTrace();
            // Clear shifts on error
            Platform.runLater(() -> shiftList.clear());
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
                if (!roleFilter.equals("All") && !staff.getRole().equals(roleFilter)) {
                    continue;
                }
                
                if (statusFilter.equals("Active") && !staff.isActive()) {
                    continue;
                }
                if (statusFilter.equals("Inactive") && staff.isActive()) {
                    continue;
                }
                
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
            Manager mgr = (Manager) staff;
            dept = "Department: " + (mgr.getDepartment() != null ? mgr.getDepartment() : "N/A");
        }
        if (detailsDepartmentLabel != null) detailsDepartmentLabel.setText(dept);
        
        try {
            double weeklyHours = shiftDAO.getWeeklyHours(staff.getId());
            if (detailsWeeklyHoursLabel != null) {
                detailsWeeklyHoursLabel.setText(String.format("Weekly Hours: %.1f", weeklyHours));
                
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
    
    @FXML
    private void addStaff() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Add New Staff Member");
        dialog.setHeaderText("Enter Staff Information");
        
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        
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
        departmentField.setPromptText("Specialization");
        TextField licenseField = new TextField();
        licenseField.setPromptText("License Number");
        
        roleCombo.setOnAction(e -> {
            boolean isDoctor = "DOCTOR".equals(roleCombo.getValue());
            licenseField.setVisible(isDoctor);
            licenseField.setManaged(isDoctor);
            departmentField.setPromptText(isDoctor ? "Specialization" : "Department");
        });
        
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
            try {
                if (idField.getText().trim().isEmpty() || 
                    nameField.getText().trim().isEmpty() ||
                    usernameField.getText().trim().isEmpty()) {
                    showAlert(Alert.AlertType.ERROR, "Validation Error", 
                        "Please fill in all required fields");
                    return;
                }
                
                Staff existingStaff = staffDAO.getById(idField.getText().trim());
                if (existingStaff != null) {
                    showAlert(Alert.AlertType.ERROR, "Duplicate ID", 
                        "Staff member with this ID already exists!");
                    return;
                }
                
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
                    }
                }
                
            } catch (Exception e) {
                e.printStackTrace();
                showAlert(Alert.AlertType.ERROR, "Error", 
                    "Failed to add staff: " + e.getMessage());
            }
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
        
        // Password Tab
        Tab passwordTab = new Tab("Password");
        passwordTab.setClosable(false);
        GridPane passwordGrid = new GridPane();
        passwordGrid.setHgap(10);
        passwordGrid.setVgap(10);
        passwordGrid.setPadding(new Insets(20));
        
        CheckBox changePasswordCheck = new CheckBox("Change Password");
        PasswordField newPasswordField = new PasswordField();
        newPasswordField.setPromptText("New Password");
        newPasswordField.setDisable(true);
        
        Button resetButton = new Button("Reset to temp123");
        resetButton.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");
        
        changePasswordCheck.setOnAction(e -> {
            newPasswordField.setDisable(!changePasswordCheck.isSelected());
        });
        
        resetButton.setOnAction(e -> {
            changePasswordCheck.setSelected(true);
            newPasswordField.setText("temp123");
            newPasswordField.setDisable(false);
        });
        
        passwordGrid.add(changePasswordCheck, 0, 0);
        passwordGrid.add(new Label("New Password:"), 0, 1);
        passwordGrid.add(newPasswordField, 1, 1);
        passwordGrid.add(resetButton, 1, 2);
        
        passwordTab.setContent(passwordGrid);
        
        tabPane.getTabs().addAll(basicTab, passwordTab);
        dialog.getDialogPane().setContent(tabPane);
        dialog.getDialogPane().setPrefWidth(450);
        
        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);
        
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                try {
                    selectedStaff.setName(nameField.getText().trim());
                    selectedStaff.setAge(Integer.parseInt(ageField.getText()));
                    selectedStaff.setGender(genderCombo.getValue());
                    selectedStaff.setActive(activeCheckBox.isSelected());
                    
                    if (selectedStaff instanceof Doctor) {
                        ((Doctor) selectedStaff).setSpecialization(departmentField.getText().trim());
                    } else if (selectedStaff instanceof Nurse) {
                        ((Nurse) selectedStaff).setDepartment(departmentField.getText().trim());
                    } else if (selectedStaff instanceof Manager) {
                        ((Manager) selectedStaff).setDepartment(departmentField.getText().trim());
                    }
                    
                    if (changePasswordCheck.isSelected() && !newPasswordField.getText().isEmpty()) {
                        selectedStaff.setPassword(newPasswordField.getText());
                        staffDAO.updateStaffPassword(selectedStaff.getId(), newPasswordField.getText());
                    }
                    
                    staffDAO.updateStaff(selectedStaff);
                    loadStaffData();
                    showStaffDetails(selectedStaff);
                    
                    showAlert(Alert.AlertType.INFORMATION, "Success", 
                        "Staff member updated successfully!");
                    
                    return selectedStaff;
                    
                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Error", 
                        "Failed to update: " + e.getMessage());
                }
            }
            return null;
        });
        
        dialog.showAndWait();
    }
    
    @FXML
    private void addShift() {
        if (selectedStaff == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", 
                "Please select a staff member to assign shift");
            return;
        }
        
        if (!(selectedStaff instanceof Doctor || selectedStaff instanceof Nurse)) {
            showAlert(Alert.AlertType.WARNING, "Invalid Staff Type", 
                "Only Doctors and Nurses can be assigned shifts");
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
                            "Cannot exceed 8 hours per day!\nCurrent: " + existingHours + 
                            " hours, New: " + newHours + " hours");
                    }
                    
                    // Check for overlaps
                    if (shiftDAO.hasOverlappingShift(selectedStaff.getId(), 
                            dayCombo.getValue(), startTime, endTime)) {
                        throw new IllegalStateException("Shift overlaps with existing shift!");
                    }
                    
                    // Create and save shift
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
                        // Immediately refresh the shifts display
                        loadStaffShifts(selectedStaff.getId());
                        showStaffDetails(selectedStaff);
                        
                        showAlert(Alert.AlertType.INFORMATION, "Success", 
                            "Shift added successfully!");
                        
                        return shift;
                    }
                    
                } catch (IllegalStateException e) {
                    showAlert(Alert.AlertType.ERROR, "Compliance Error", e.getMessage());
                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Error", 
                        "Failed to add shift: " + e.getMessage());
                }
            }
            return null;
        });
        
        dialog.showAndWait();
    }
    
    // NEW: Edit Shift Method
    private void editShift() {
        if (shiftTable == null) return;
        
        Shift selectedShift = shiftTable.getSelectionModel().getSelectedItem();
        if (selectedShift == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", 
                "Please select a shift to edit");
            return;
        }
        
        Dialog<Shift> dialog = new Dialog<>();
        dialog.setTitle("Edit Shift");
        dialog.setHeaderText("Edit shift for " + selectedStaff.getName());
        
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20, 150, 10, 10));
        
        ComboBox<DayOfWeek> dayCombo = new ComboBox<>();
        dayCombo.setItems(FXCollections.observableArrayList(DayOfWeek.values()));
        dayCombo.setValue(selectedShift.getDayOfWeek());
        
        ComboBox<String> shiftTypeCombo = new ComboBox<>();
        TextField startTimeField = new TextField();
        TextField endTimeField = new TextField();
        
        // Setup based on staff type
        if (selectedStaff instanceof Doctor) {
            shiftTypeCombo.setItems(FXCollections.observableArrayList("DOCTOR"));
            shiftTypeCombo.setValue(selectedShift.getShiftType());
            startTimeField.setText(selectedShift.getStartTime().toString());
            endTimeField.setText(selectedShift.getEndTime().toString());
            startTimeField.setEditable(false);
            endTimeField.setEditable(false);
        } else if (selectedStaff instanceof Nurse) {
            shiftTypeCombo.setItems(FXCollections.observableArrayList("MORNING", "AFTERNOON"));
            shiftTypeCombo.setValue(selectedShift.getShiftType());
            startTimeField.setText(selectedShift.getStartTime().toString());
            endTimeField.setText(selectedShift.getEndTime().toString());
            
            shiftTypeCombo.setOnAction(e -> {
                if ("MORNING".equals(shiftTypeCombo.getValue())) {
                    startTimeField.setText("08:00");
                    endTimeField.setText("16:00");
                } else if ("AFTERNOON".equals(shiftTypeCombo.getValue())) {
                    startTimeField.setText("14:00");
                    endTimeField.setText("22:00");
                }
            });
            
            startTimeField.setEditable(false);
            endTimeField.setEditable(false);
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
        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);
        
        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                try {
                    LocalTime startTime = LocalTime.parse(startTimeField.getText());
                    LocalTime endTime = LocalTime.parse(endTimeField.getText());
                    
                    // Update shift object
                    selectedShift.setDayOfWeek(dayCombo.getValue());
                    selectedShift.setStartTime(startTime);
                    selectedShift.setEndTime(endTime);
                    selectedShift.setShiftType(shiftTypeCombo.getValue());
                    
                    // Update in database
                    shiftDAO.updateShift(selectedShift);
                    
                    // Refresh display
                    loadStaffShifts(selectedStaff.getId());
                    showStaffDetails(selectedStaff);
                    
                    showAlert(Alert.AlertType.INFORMATION, "Success", 
                        "Shift updated successfully!");
                    
                    return selectedShift;
                    
                } catch (Exception e) {
                    showAlert(Alert.AlertType.ERROR, "Error", 
                        "Failed to update shift: " + e.getMessage());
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
                showAlert(Alert.AlertType.ERROR, "Error", 
                    "Failed to remove shift: " + e.getMessage());
            }
        }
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
                    "Staff member deactivated!");
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Error", 
                    "Failed to delete staff: " + e.getMessage());
            }
        }
    }
    
    @FXML
    private void resetPassword() {
        if (selectedStaff == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", 
                "Please select a staff member");
            return;
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Reset Password");
        confirm.setHeaderText("Reset Password for " + selectedStaff.getName());
        confirm.setContentText("Reset password to: temp123");
        
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                staffDAO.updateStaffPassword(selectedStaff.getId(), "temp123");
                showAlert(Alert.AlertType.INFORMATION, "Success", 
                    "Password reset to: temp123");
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "Error", 
                    "Failed to reset password: " + e.getMessage());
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
                    (morningNurses >= 2 && afternoonNurses >= 2) ? "✓" : "✗"));
            }
            
            report.append("\nDOCTOR COVERAGE (10am-11am):\n");
            for (DayOfWeek day : DayOfWeek.values()) {
                List<Shift> doctorShifts = shiftDAO.getShiftsByDay(day).stream()
                    .filter(s -> s.getShiftType().equals("DOCTOR"))
                    .collect(Collectors.toList());
                
                report.append(String.format("  %s: %d doctor(s) %s\n",
                    day, doctorShifts.size(), 
                    doctorShifts.size() >= 1 ? "✓" : "✗"));
            }
            
            report.append("\n8-HOUR LIMIT:\n");
            List<Staff> allStaff = staffDAO.getAllStaff();
            boolean anyViolations = false;
            
            for (Staff staff : allStaff) {
                for (DayOfWeek day : DayOfWeek.values()) {
                    double hours = shiftDAO.getDayHours(staff.getId(), day);
                    if (hours > 8) {
                        report.append(String.format("  ✗ %s on %s: %.1f hours\n",
                            staff.getName(), day, hours));
                        anyViolations = true;
                    }
                }
            }
            
            if (!anyViolations) {
                report.append("  ✓ All staff within limit\n");
            }
            
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Compliance Report");
            alert.setHeaderText(null);
            
            TextArea textArea = new TextArea(report.toString());
            textArea.setEditable(false);
            textArea.setPrefRowCount(20);
            
            alert.getDialogPane().setContent(textArea);
            alert.showAndWait();
            
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Error", 
                "Failed to check compliance: " + e.getMessage());
        }
    }
    
    private void addSampleDataIfEmpty() {
        try {
            List<Staff> existingStaff = staffDAO.getAllStaff();
            if (existingStaff.isEmpty()) {
                System.out.println("Adding sample staff...");
                
                Doctor doctor = new Doctor("D001", "Dr. Smith", 45, "M", 
                    "drsmith", "doctor123", "Cardiology", "LIC12345");
                staffDAO.addStaff(doctor);
                
                Nurse nurse1 = new Nurse("N001", "Nurse Johnson", 32, "F",
                    "njohnson", "nurse123", "Emergency");
                staffDAO.addStaff(nurse1);
                
                Nurse nurse2 = new Nurse("N002", "Nurse Williams", 28, "F",
                    "nwilliams", "nurse456", "Pediatrics");
                staffDAO.addStaff(nurse2);
                
                loadStaffData();
            }
        } catch (Exception e) {
            System.err.println("Failed to add sample data: " + e.getMessage());
        }
    }
    
    private void enableManagerButtons() {
        if (addStaffButton != null) addStaffButton.setDisable(false);
        if (editStaffButton != null) editStaffButton.setDisable(false);
        if (deleteStaffButton != null) deleteStaffButton.setDisable(false);
        if (resetPasswordButton != null) resetPasswordButton.setDisable(false);
        if (addShiftButton != null) addShiftButton.setDisable(false);
        if (removeShiftButton != null) removeShiftButton.setDisable(false);
        if (checkComplianceButton != null) checkComplianceButton.setDisable(false);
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
    
    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}