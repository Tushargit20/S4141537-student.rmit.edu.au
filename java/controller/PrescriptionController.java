// ============= PrescriptionController.java =============
package com.rmit.healthcare.controller;

import com.rmit.healthcare.model.Staff;
import com.rmit.healthcare.model.User;
import com.rmit.healthcare.util.SessionManager;
import com.rmit.healthcare.service.ShiftManagementService;
import java.time.LocalDateTime;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.util.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import com.rmit.healthcare.model.*;
import com.rmit.healthcare.service.CareHome;
import com.rmit.healthcare.dao.*;
import com.rmit.healthcare.exception.UnauthorizedAccessException;
import com.rmit.healthcare.util.SessionManager;

import java.awt.TextField;
import java.net.URL;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Controller for prescription and medication management interface.
 * Design Decision: Manages prescription creation by doctors and medication administration by nurses.
 * Implements role-based functionality for medical staff.
 */
public class PrescriptionController implements Initializable {
    private static final Logger LOGGER = Logger.getLogger(PrescriptionController.class.getName());
    
    // FXML Components - Prescription Tab
    @FXML private TabPane mainTabPane;
    @FXML private Tab prescriptionTab;
    @FXML private Tab medicationTab;
    
    // Prescription Components
    @FXML private ComboBox<Patient> patientCombo;
    @FXML private TextArea diagnosisArea;
    @FXML private TextField validDaysField;
    @FXML private TextArea notesArea;
    @FXML private VBox medicineListBox;
    @FXML private Button addMedicineButton;
    @FXML private Button savePrescriptionButton;
    @FXML private Button clearFormButton;
    
    // Medicine Form Components
    @FXML private TextField medicineNameField;
    @FXML private TextField dosageField;
    @FXML private ComboBox<String> frequencyCombo;
    @FXML private TextField administrationTimeField;
    @FXML private ComboBox<String> routeCombo;
    @FXML private TextArea instructionsArea;
    
    // Prescription History Table
    @FXML private TableView<Prescription> prescriptionTable;
    @FXML private TableColumn<Prescription, String> prescIdColumn;
    @FXML private TableColumn<Prescription, String> prescPatientColumn;
    @FXML private TableColumn<Prescription, String> prescDoctorColumn;
    @FXML private TableColumn<Prescription, String> prescDateColumn;
    @FXML private TableColumn<Prescription, String> prescDiagnosisColumn;
    @FXML private TableColumn<Prescription, String> prescStatusColumn;
    
    // Medication Administration Components
    @FXML private TableView<MedicationRecord> pendingMedicationTable;
    @FXML private TableColumn<MedicationRecord, String> medPatientColumn;
    @FXML private TableColumn<MedicationRecord, String> medBedColumn;
    @FXML private TableColumn<MedicationRecord, String> medMedicineColumn;
    @FXML private TableColumn<MedicationRecord, String> medDosageColumn;
    @FXML private TableColumn<MedicationRecord, String> medScheduledColumn;
    @FXML private TableColumn<MedicationRecord, String> medStatusColumn;
    
    @FXML private Button administerButton;
    @FXML private Button skipMedicationButton;
    @FXML private Button viewPrescriptionButton;
    
    // Medication History Table
    @FXML private TableView<MedicationRecord> medicationHistoryTable;
    @FXML private ComboBox<Patient> historyPatientCombo;
    @FXML private DatePicker historyDatePicker;
    
    // Statistics Panel
    @FXML private Label totalPrescriptionsLabel;
    @FXML private Label activePrescriptionsLabel;
    @FXML private Label pendingMedicationsLabel;
    @FXML private Label complianceRateLabel;
    
    // Data
    private ObservableList<Prescription> prescriptionList;
    private ObservableList<MedicationRecord> pendingMedicationList;
    private ObservableList<MedicationRecord> medicationHistoryList;
    private ObservableList<Medicine> currentMedicines;
    private ObservableList<Patient> patientList;
    
    // Services and DAOs
    private CareHome careHome;
    private PrescriptionDAO prescriptionDAO;
    private PatientDAO patientDAO;
    private Staff currentUser;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        careHome = CareHome.getInstance();
        prescriptionDAO = new PrescriptionDAO();
        patientDAO = new PatientDAO();
        currentUser = SessionManager.getInstance().getCurrentStaff();
        
        initializeLists();
        setupTables();
        setupComboBoxes();
        loadData();
        configureAccessControl();
        updateStatistics();
    }
    
    /**
     * Initialize observable lists
     */
    private void initializeLists() {
        prescriptionList = FXCollections.observableArrayList();
        pendingMedicationList = FXCollections.observableArrayList();
        medicationHistoryList = FXCollections.observableArrayList();
        currentMedicines = FXCollections.observableArrayList();
        patientList = FXCollections.observableArrayList();
    }
    
    /**
     * Setup tables
     */
    private void setupTables() {
        // Prescription table
        prescIdColumn.setCellValueFactory(new PropertyValueFactory<>("prescriptionId"));
        prescDateColumn.setCellValueFactory(cellData -> 
            new SimpleStringProperty(new SimpleDateFormat("yyyy-MM-dd HH:mm")
                .format(cellData.getValue().getPrescriptionDate())));
        prescDiagnosisColumn.setCellValueFactory(new PropertyValueFactory<>("diagnosis"));
        
        prescPatientColumn.setCellValueFactory(cellData -> {
            try {
                Patient patient = patientDAO.getById(cellData.getValue().getPatientId());
                return new SimpleStringProperty(patient != null ? patient.getName() : "Unknown");
            } catch (SQLException e) {
                return new SimpleStringProperty("Error");
            }
        });
        
        prescDoctorColumn.setCellValueFactory(cellData -> 
            new SimpleStringProperty(cellData.getValue().getDoctorId()));
        
        prescStatusColumn.setCellValueFactory(cellData -> 
            new SimpleStringProperty(cellData.getValue().isActive() ? "Active" : "Inactive"));
        
        prescriptionTable.setItems(prescriptionList);
        
        // Pending medication table
        medPatientColumn.setCellValueFactory(cellData -> {
            try {
                Patient patient = patientDAO.getById(cellData.getValue().getPatientId());
                return new SimpleStringProperty(patient != null ? patient.getName() : "Unknown");
            } catch (SQLException e) {
                return new SimpleStringProperty("Error");
            }
        });
        
        medBedColumn.setCellValueFactory(cellData -> {
            try {
                Patient patient = patientDAO.getById(cellData.getValue().getPatientId());
                return new SimpleStringProperty(patient != null && patient.getCurrentBedId() != null ? 
                    patient.getCurrentBedId() : "N/A");
            } catch (SQLException e) {
                return new SimpleStringProperty("Error");
            }
        });
        
        medMedicineColumn.setCellValueFactory(cellData -> 
            new SimpleStringProperty(cellData.getValue().getMedicine().getName()));
        
        medDosageColumn.setCellValueFactory(cellData -> 
            new SimpleStringProperty(cellData.getValue().getMedicine().getDosage()));
        
        medScheduledColumn.setCellValueFactory(cellData -> 
            new SimpleStringProperty(new SimpleDateFormat("HH:mm")
                .format(cellData.getValue().getScheduledTime())));
        
        medStatusColumn.setCellValueFactory(cellData -> 
            new SimpleStringProperty(cellData.getValue().wasAdministered() ? "Given" : "Pending"));
        
        pendingMedicationTable.setItems(pendingMedicationList);
        
        // Add selection listeners
        prescriptionTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldSelection, newSelection) -> {
                if (newSelection != null) {
                    showPrescriptionDetails(newSelection);
                }
            }
        );
        
        pendingMedicationTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldSelection, newSelection) -> {
                updateMedicationButtons(newSelection != null);
            }
        );
    }
    
    /**
     * Setup combo boxes
     */
    private void setupComboBoxes() {
        // Frequency combo
        frequencyCombo.setItems(FXCollections.observableArrayList(
            "Once daily", "Twice daily", "Three times daily", "Four times daily",
            "Every 4 hours", "Every 6 hours", "Every 8 hours", "Every 12 hours",
            "As needed", "Before meals", "After meals", "At bedtime"
        ));
        
        // Route combo
        routeCombo.setItems(FXCollections.observableArrayList(
            "Oral", "IV", "IM", "SC", "Topical", "Inhaled", "Rectal", "Sublingual"
        ));
        
        // Patient combo converter
        StringConverter patientConverter = new StringConverter<Patient>() {
            @Override
            public String toString(Patient patient) {
                if (patient == null) return "";
                return patient.getName() + " (ID: " + patient.getId() + ")";
            }
            
            @Override
            public Patient fromString(String string) {
                return null;
            }
        };
        
        patientCombo.setConverter(patientConverter);
        historyPatientCombo.setConverter(patientConverter);
        
        // Add listeners
        patientCombo.setOnAction(e -> loadPatientPrescriptions());
        historyPatientCombo.setOnAction(e -> loadMedicationHistory());
        historyDatePicker.setOnAction(e -> loadMedicationHistory());
    }
    
    /**
     * Load data
     */
    private void loadData() {
        loadPatients();
        loadAllPrescriptions();
        loadPendingMedications();
        
        // Schedule auto-refresh for pending medications
        scheduleAutoRefresh();
    }
    
    /**
     * Load patients
     */
    private void loadPatients() {
        try {
            List<Patient> patients = patientDAO.getAllActivePatients();
            patientList.clear();
            patientList.addAll(patients);
            
            patientCombo.setItems(patientList);
            historyPatientCombo.setItems(patientList);
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error loading patients", e);
            showAlert(Alert.AlertType.ERROR, "Database Error", 
                "Failed to load patients: " + e.getMessage());
        }
    }
    
    /**
     * Load all prescriptions
     */
    private void loadAllPrescriptions() {
        try {
            prescriptionList.clear();
            
            if (currentUser instanceof Doctor) {
                // Load only doctor's prescriptions
                List<Prescription> prescriptions = prescriptionDAO.getDoctorPrescriptions(currentUser.getId());
                prescriptionList.addAll(prescriptions);
            } else {
                // Load all prescriptions for viewing
                for (Patient patient : patientList) {
                    List<Prescription> prescriptions = prescriptionDAO.getPatientPrescriptions(patient.getId());
                    prescriptionList.addAll(prescriptions);
                }
            }
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error loading prescriptions", e);
        }
    }
    
    /**
     * Load patient prescriptions
     */
    private void loadPatientPrescriptions() {
        Patient selected = patientCombo.getValue();
        if (selected == null) return;
        
        try {
            List<Prescription> prescriptions = prescriptionDAO.getActivePatientPrescriptions(selected.getId());
            
            // Show active prescriptions in UI
            if (!prescriptions.isEmpty()) {
                showAlert(Alert.AlertType.INFORMATION, "Active Prescriptions", 
                    "Patient has " + prescriptions.size() + " active prescription(s)");
            }
            
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error loading patient prescriptions", e);
        }
    }
    
    /**
     * Load pending medications
     */
    private void loadPendingMedications() {
        if (!(currentUser instanceof Nurse)) {
            return;
        }
        
        try {
            List<MedicationRecord> pending = prescriptionDAO.getPendingMedications(currentUser.getId());
            pendingMedicationList.clear();
            pendingMedicationList.addAll(pending);
            
            // Highlight overdue medications
            pendingMedicationTable.setRowFactory(tv -> new TableRow<MedicationRecord>() {
                @Override
                protected void updateItem(MedicationRecord item, boolean empty) {
                    super.updateItem(item, empty);
                    
                    if (item == null || empty) {
                        setStyle("");
                    } else {
                        long overdueMinutes = (System.currentTimeMillis() - 
                            item.getScheduledTime().getTime()) / (60 * 1000);
                        
                        if (overdueMinutes > 60) {
                            setStyle("-fx-background-color: #ffcccc;"); // Red for very overdue
                        } else if (overdueMinutes > 30) {
                            setStyle("-fx-background-color: #fff3cd;"); // Yellow for overdue
                        } else {
                            setStyle("");
                        }
                    }
                }
            });
            
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error loading pending medications", e);
        }
    }
    
    /**
     * Load medication history
     */
    private void loadMedicationHistory() {
        Patient patient = historyPatientCombo.getValue();
        if (patient == null) return;
        
        try {
            List<MedicationRecord> history = prescriptionDAO.getPatientMedicationRecords(patient.getId());
            
            // Filter by date if selected
            if (historyDatePicker.getValue() != null) {
                Date selectedDate = java.sql.Date.valueOf(historyDatePicker.getValue());
                history = history.stream()
                    .filter(record -> {
                        Date recordDate = record.getScheduledTime();
                        return isSameDay(recordDate, selectedDate);
                    })
                    .collect(java.util.stream.Collectors.toList());
            }
            
            medicationHistoryList.clear();
            medicationHistoryList.addAll(history);
            medicationHistoryTable.setItems(medicationHistoryList);
            
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error loading medication history", e);
        }
    }
    
    /**
     * Configure access control
     */
    private void configureAccessControl() {
        if (currentUser instanceof Doctor) {
            // Doctors can create prescriptions
            medicationTab.setDisable(true);
            administerButton.setDisable(true);
            skipMedicationButton.setDisable(true);
        } else if (currentUser instanceof Nurse) {
            // Nurses can administer medications
            prescriptionTab.setDisable(true);
            savePrescriptionButton.setDisable(true);
            addMedicineButton.setDisable(true);
        } else {
            // Others have limited access
            savePrescriptionButton.setDisable(true);
            administerButton.setDisable(true);
        }
    }
    
    /**
     * Add medicine to prescription
     */
    @FXML
    private void addMedicine() {
        String name = medicineNameField.getText().trim();
        String dosage = dosageField.getText().trim();
        String frequency = frequencyCombo.getValue();
        String time = administrationTimeField.getText().trim();
        String route = routeCombo.getValue();
        String instructions = instructionsArea.getText().trim();
        
        if (name.isEmpty() || dosage.isEmpty() || frequency == null || route == null) {
            showAlert(Alert.AlertType.WARNING, "Incomplete Information", 
                "Please fill in all required medicine fields");
            return;
        }
        
        Medicine medicine = new Medicine(
            "MED-" + UUID.randomUUID().toString(),
            name, dosage, frequency, time, route
        );
        medicine.setInstructions(instructions);
        
        currentMedicines.add(medicine);
        
        // Add to UI list
        HBox medicineItem = new HBox(10);
        medicineItem.setPadding(new Insets(5));
        medicineItem.setStyle("-fx-border-color: #ccc; -fx-border-radius: 3;");
        
        Label medicineLabel = new Label(String.format("%s - %s, %s via %s", 
            name, dosage, frequency, route));
        Button removeBtn = new Button("Remove");
        removeBtn.setOnAction(e -> {
            currentMedicines.remove(medicine);
            medicineListBox.getChildren().remove(medicineItem);
        });
        
        medicineItem.getChildren().addAll(medicineLabel, removeBtn);
        medicineListBox.getChildren().add(medicineItem);
        
        // Clear form
        clearMedicineForm();
    }
    
    /**
     * Save prescription
     */
    @FXML
    private void savePrescription() {
        Patient patient = patientCombo.getValue();
        String diagnosis = diagnosisArea.getText().trim();
        String notes = notesArea.getText().trim();
        
        if (patient == null || diagnosis.isEmpty() || currentMedicines.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Incomplete Prescription", 
                "Please select patient, enter diagnosis, and add at least one medicine");
            return;
        }
        
        if (currentUser instanceof Doctor) {
            try {
                if (!ShiftManagementService.getInstance().isStaffOnShift(
                        currentUser.getId(), LocalDateTime.now())) {
                    showAlert(Alert.AlertType.ERROR, "Not on Shift", 
                        "You must be on shift to create prescriptions");
                    return;
                }
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Error checking shift status", e);
            }
        }
        
        
        try {
            Prescription prescription = new Prescription(
                "PRESC-" + UUID.randomUUID().toString(),
                patient.getId(),
                currentUser.getId(),
                diagnosis
            );
            prescription.setNotes(notes);
            
            // Set validity period
            String validDays = validDaysField.getText().trim();
            if (!validDays.isEmpty()) {
                Calendar cal = Calendar.getInstance();
                cal.add(Calendar.DAY_OF_MONTH, Integer.parseInt(validDays));
                prescription.setValidUntil(cal.getTime());
            }
            
            // Add medicines
            for (Medicine medicine : currentMedicines) {
                prescription.addMedicine(medicine);
            }
            
            // Save prescription
            careHome.addPrescription(prescription);
            
            // Generate medication schedule
            prescriptionDAO.generateMedicationSchedule();
            
            // Clear form
            clearPrescriptionForm();
            
            // Reload data
            loadAllPrescriptions();
            updateStatistics();
            
            showAlert(Alert.AlertType.INFORMATION, "Success", 
                "Prescription saved successfully!");
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error saving prescription", e);
            showAlert(Alert.AlertType.ERROR, "Error", 
                "Failed to save prescription: " + e.getMessage());
        }
    }
    
    /**
     * Clear prescription form
     */
    @FXML
    private void clearPrescriptionForm() {
        patientCombo.setValue(null);
        diagnosisArea.clear();
        validDaysField.setText("30");
        notesArea.clear();
        medicineListBox.getChildren().clear();
        currentMedicines.clear();
        clearMedicineForm();
    }
    
    /**
     * Clear medicine form
     */
    private void clearMedicineForm() {
        ((List<Prescription>) medicineNameField).clear();
        ((List<Prescription>) dosageField).clear();
        frequencyCombo.setValue(null);
        ((List<Prescription>) administrationTimeField).clear();
        routeCombo.setValue(null);
        instructionsArea.clear();
    }
    
    /**
     * Administer selected medication
     */
    @FXML
    private void administerMedication() {
//        MedicationRecord selected = pendingMedicationTable.getSelectionModel().getSelectedItem();
        
        // Nurses must be on shift to administer
        if (currentUser instanceof Nurse) {
            try {
                if (!ShiftManagementService.getInstance().isStaffOnShift(
                        currentUser.getId(), LocalDateTime.now())) {
                    showAlert(Alert.AlertType.ERROR, "Not on Shift", 
                        "You must be on shift to administer medications");
                    return;
                }
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Error checking shift status", e);
            }
        }
        
        MedicationRecord selected = pendingMedicationTable.getSelectionModel().getSelectedItem();
        
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Administer Medication");
        dialog.setHeaderText("Administering: " + selected.getMedicine().getName());
        dialog.setContentText("Notes (optional):");
        
        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            try {
                prescriptionDAO.markMedicationAsAdministered(
                    selected.getRecordId(),
                    currentUser.getId(),
                    result.get()
                );
                
                loadPendingMedications();
                updateStatistics();
                
                showAlert(Alert.AlertType.INFORMATION, "Success", 
                    "Medication administered successfully!");
                
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "Error administering medication", e);
                showAlert(Alert.AlertType.ERROR, "Error", 
                    "Failed to record administration: " + e.getMessage());
            }
        }
    }
    
    /**
     * Skip medication with reason
     */
    @FXML
    private void skipMedication() {
        MedicationRecord selected = pendingMedicationTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Skip Medication");
        dialog.setHeaderText("Skipping: " + selected.getMedicine().getName());
        dialog.setContentText("Reason for not administering:");
        
        Optional<String> result = dialog.showAndWait();
        if (result.isPresent() && !result.get().trim().isEmpty()) {
            try {
                prescriptionDAO.markMedicationAsNotGiven(
                    selected.getRecordId(),
                    currentUser.getId(),
                    result.get()
                );
                
                loadPendingMedications();
                updateStatistics();
                
                showAlert(Alert.AlertType.INFORMATION, "Recorded", 
                    "Medication skip reason recorded");
                
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "Error skipping medication", e);
                showAlert(Alert.AlertType.ERROR, "Error", 
                    "Failed to record skip reason: " + e.getMessage());
            }
        }
    }
    
    /**
     * View prescription details
     */
    @FXML
    private void viewPrescriptionDetails() {
        Prescription selected = prescriptionTable.getSelectionModel().getSelectedItem();
        if (selected == null) return;
        
        showPrescriptionDetails(selected);
    }
    
    /**
     * Show prescription details
     */
    private void showPrescriptionDetails(Prescription prescription) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Prescription Details");
        alert.setHeaderText("Prescription ID: " + prescription.getPrescriptionId());
        
        StringBuilder details = new StringBuilder();
        details.append("Date: ").append(prescription.getPrescriptionDate()).append("\n");
        details.append("Valid Until: ").append(prescription.getValidUntil()).append("\n");
        details.append("Diagnosis: ").append(prescription.getDiagnosis()).append("\n");
        details.append("Notes: ").append(prescription.getNotes()).append("\n\n");
        details.append("Medicines:\n");
        
        for (Medicine medicine : prescription.getMedicines()) {
            details.append("  • ").append(medicine.toString()).append("\n");
            if (medicine.getInstructions() != null && !medicine.getInstructions().isEmpty()) {
                details.append("    Instructions: ").append(medicine.getInstructions()).append("\n");
            }
        }
        
        alert.setContentText(details.toString());
        alert.showAndWait();
    }
    
    /**
     * Update medication buttons
     */
    private void updateMedicationButtons(boolean hasSelection) {
        administerButton.setDisable(!hasSelection);
        skipMedicationButton.setDisable(!hasSelection);
        viewPrescriptionButton.setDisable(!hasSelection);
    }
    
    /**
     * Update statistics
     */
    private void updateStatistics() {
        try {
            // Total prescriptions
            totalPrescriptionsLabel.setText(String.valueOf(prescriptionList.size()));
            
            // Active prescriptions
            long active = prescriptionList.stream()
                .filter(Prescription::isActive)
                .count();
            activePrescriptionsLabel.setText(String.valueOf(active));
            
            // Pending medications
            pendingMedicationsLabel.setText(String.valueOf(pendingMedicationList.size()));
            
            // Calculate compliance rate (example)
            if (!medicationHistoryList.isEmpty()) {
                long administered = medicationHistoryList.stream()
                    .filter(MedicationRecord::wasAdministered)
                    .count();
                double rate = (double) administered / medicationHistoryList.size() * 100;
                complianceRateLabel.setText(String.format("%.1f%%", rate));
            }
            
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Error updating statistics", e);
        }
    }
    
    /**
     * Schedule auto-refresh
     */
    private void scheduleAutoRefresh() {
        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(
                javafx.util.Duration.minutes(5),
                e -> {
                    loadPendingMedications();
                    updateStatistics();
                }
            )
        );
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();
    }
    
    /**
     * Check if two dates are the same day
     */
    private boolean isSameDay(Date date1, Date date2) {
        Calendar cal1 = Calendar.getInstance();
        cal1.setTime(date1);
        Calendar cal2 = Calendar.getInstance();
        cal2.setTime(date2);
        
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR);
    }
    
    /**
     * Show alert dialog
     */
    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setContentText(content);
        alert.showAndWait();
    }
}