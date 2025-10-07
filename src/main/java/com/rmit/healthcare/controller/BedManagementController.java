package com.rmit.healthcare.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import java.sql.*;
import java.util.*;
import java.util.logging.Logger;
import java.util.logging.Level;
import com.rmit.healthcare.dao.DatabaseConnection;
import javafx.scene.input.MouseButton;

/**
 * Complete Bed Management Controller with real-time database synchronization
 * This version syncs with patient table to show actual bed occupancy
 */
public class BedManagementController {
    private static final Logger LOGGER = Logger.getLogger(BedManagementController.class.getName());
    
    // FXML Components
    @FXML private ComboBox<String> wardFilterCombo;
    @FXML private CheckBox showEmptyOnlyCheck;
    @FXML private CheckBox showIsolationOnlyCheck;
    @FXML private TextField searchField;
    @FXML private Button refreshButton;
    
    @FXML private Label totalBedsLabel;
    @FXML private Label occupiedBedsLabel;
    @FXML private Label availableBedsLabel;
    @FXML private Label isolationBedsLabel;
    @FXML private Label occupancyRateLabel;
    @FXML private ProgressBar occupancyProgressBar;
    
    @FXML private VBox mainContainer;
    @FXML private HBox wardsContainer;
    @FXML private HBox legendContainer;
    
    @FXML private VBox bedInfoPanel;
    @FXML private Label selectedBedLabel;
    @FXML private Label selectedRoomLabel;
    @FXML private Label selectedWardLabel;
    @FXML private Label selectedPatientLabel;
    @FXML private Label selectedConditionLabel;
    @FXML private Label selectedAdmissionLabel;
    @FXML private Button admitButton;
    @FXML private Button transferButton;
    @FXML private Button dischargeButton;
    @FXML private Button viewDetailsButton;
    
    // Data structures
    private Map<String, Rectangle> bedRectangles = new HashMap<>();
    private Map<String, BedInfo> bedData = new HashMap<>();
    private Rectangle selectedBed = null;
    private String selectedBedId = null;
    private DatabaseConnection dbConnection = DatabaseConnection.getInstance();
    
    @FXML
    public void initialize() {
        loadBedsFromDatabase();
        createWardVisualization();
        createLegend();
        updateSummaryStats();
        setupFilters();
        setupAutoRefresh();
    }
    
    /**
     * Load bed data from database - UPDATED for real-time sync with patients
     */
  
    
    /**
     * Sync bed assignments based on patient current_bed_id
     */
    private void syncBedAssignments() {
        try (Connection conn = dbConnection.getConnection()) {
            // First, ensure all beds in patient records exist in beds table
            String createMissingBeds = """
                INSERT INTO beds (bed_id, ward_id, is_occupied, patient_id)
                SELECT DISTINCT 
                    p.current_bed_id,
                    CASE 
                        WHEN p.current_bed_id LIKE 'R1-%' THEN 'W1'
                        WHEN p.current_bed_id LIKE 'R2-%' THEN 'W2'
                        ELSE 'W1'
                    END,
                    TRUE,
                    p.patient_id
                FROM patients p
                LEFT JOIN beds b ON p.current_bed_id = b.bed_id
                WHERE p.current_bed_id IS NOT NULL 
                AND p.is_discharged = FALSE
                AND b.bed_id IS NULL
            """;
            
            try (Statement stmt = conn.createStatement()) {
                int created = stmt.executeUpdate(createMissingBeds);
                if (created > 0) {
                    System.out.println("Created " + created + " missing beds from patient records");
                }
            } catch (SQLException e) {
                // Beds might already exist, that's okay
            }
            
            // Update bed occupancy based on patient assignments
            String updateOccupied = """
                UPDATE beds b
                INNER JOIN patients p ON p.current_bed_id = b.bed_id
                SET b.is_occupied = TRUE,
                    b.patient_id = p.patient_id
                WHERE p.is_discharged = FALSE
            """;
            
            try (Statement stmt = conn.createStatement()) {
                int updated = stmt.executeUpdate(updateOccupied);
                if (updated > 0) {
                    System.out.println("Updated " + updated + " occupied beds");
                }
            }
            
            // Clear beds that are no longer occupied
            String clearEmpty = """
                UPDATE beds b
                LEFT JOIN patients p ON b.patient_id = p.patient_id 
                    AND p.is_discharged = FALSE
                SET b.is_occupied = FALSE, 
                    b.patient_id = NULL
                WHERE p.patient_id IS NULL 
                    OR p.is_discharged = TRUE 
                    OR p.current_bed_id != b.bed_id
            """;
            
            try (Statement stmt = conn.createStatement()) {
                int cleared = stmt.executeUpdate(clearEmpty);
                if (cleared > 0) {
                    System.out.println("Cleared " + cleared + " empty beds");
                }
            }
            
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error syncing bed assignments", e);
        }
    }
    
    /**
     * Create default beds if none exist
     */
    private void createDefaultBeds() {
        try (Connection conn = dbConnection.getConnection()) {
            String[] ward1Beds = {"R1-B1", "R1-B2", "R1-B3", "R1-B4", 
                                 "R1-B5", "R1-B6", "R1-B7", "R1-B8",
                                 "R1-B9", "R1-B10", "R1-B11", "R1-B12"};
            String[] ward2Beds = {"R2-B1", "R2-B2", "R2-B3", "R2-B4",
                                 "R2-B5", "R2-B6", "R2-B7", "R2-B8"};
            
            String insertBed = "INSERT INTO beds (bed_id, ward_id, is_occupied, patient_id) VALUES (?, ?, FALSE, NULL)";
            
            try (PreparedStatement stmt = conn.prepareStatement(insertBed)) {
                // Ward 1 beds
                for (String bedId : ward1Beds) {
                    stmt.setString(1, bedId);
                    stmt.setString(2, "W1");
                    try {
                        stmt.executeUpdate();
                    } catch (SQLException e) {
                        // Bed might already exist, that's okay
                    }
                }
                
                // Ward 2 beds
                for (String bedId : ward2Beds) {
                    stmt.setString(1, bedId);
                    stmt.setString(2, "W2");
                    try {
                        stmt.executeUpdate();
                    } catch (SQLException e) {
                        // Bed might already exist, that's okay
                    }
                }
                
                LOGGER.info("Created default beds");
            }
            
            // Now sync with any existing patient assignments
            syncBedAssignments();
            
            // Reload beds
            loadBedsFromDatabase();
            
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Error creating default beds", e);
        }
    }
    
    /**
     * Setup filters
     */
    private void setupFilters() {
        if (wardFilterCombo != null) {
            wardFilterCombo.getItems().addAll("All Wards", "Ward 1", "Ward 2");
            wardFilterCombo.setValue("All Wards");
            wardFilterCombo.setOnAction(e -> applyFilters());
        }
        
        if (showEmptyOnlyCheck != null) {
            showEmptyOnlyCheck.setOnAction(e -> applyFilters());
        }
        
        if (showIsolationOnlyCheck != null) {
            showIsolationOnlyCheck.setOnAction(e -> applyFilters());
        }
        
        if (searchField != null) {
            searchField.textProperty().addListener((obs, old, text) -> applyFilters());
        }
    }
    
    /**
     * Create ward visualization
     */
    private void createWardVisualization() {
        if (wardsContainer == null) {
            return;
        }
        
        wardsContainer.getChildren().clear();
        bedRectangles.clear();
        
        // Group beds by ward
        Map<String, List<BedInfo>> wardGroups = new HashMap<>();
        for (BedInfo bed : bedData.values()) {
            wardGroups.computeIfAbsent(bed.wardId, k -> new ArrayList<>()).add(bed);
        }
        
        // Sort ward keys to ensure consistent order
        List<String> sortedWards = new ArrayList<>(wardGroups.keySet());
        Collections.sort(sortedWards);
        
        // Create ward displays
        for (String wardId : sortedWards) {
            List<BedInfo> beds = wardGroups.get(wardId);
            Collections.sort(beds, (a, b) -> a.bedId.compareTo(b.bedId));
            VBox wardBox = createWardDisplay(wardId, beds);
            wardsContainer.getChildren().add(wardBox);
        }
    }
    
    /**
     * Create ward display
     */
    private VBox createWardDisplay(String wardId, List<BedInfo> beds) {
        VBox wardBox = new VBox(10);
        wardBox.setPadding(new Insets(15));
        wardBox.setStyle("-fx-border-color: #333; -fx-border-width: 2; " +
                        "-fx-border-radius: 10; -fx-background-radius: 10; " +
                        "-fx-background-color: #f9f9f9;");
        wardBox.setPrefWidth(300);
        
        // Ward title
        String wardName = wardId.equals("W1") ? "Ward 1 - General" : 
                         wardId.equals("W2") ? "Ward 2 - ICU" : "Ward " + wardId;
        Label titleLabel = new Label(wardName);
        titleLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold;");
        
        // Bed grid
        GridPane bedGrid = new GridPane();
        bedGrid.setHgap(10);
        bedGrid.setVgap(10);
        bedGrid.setPadding(new Insets(10));
        
        int row = 0, col = 0;
        for (BedInfo bed : beds) {
            Rectangle bedRect = createBedRectangle(bed);
            bedRectangles.put(bed.bedId, bedRect);
            
            // Add bed number label
            VBox bedContainer = new VBox(2);
            bedContainer.setAlignment(Pos.CENTER);
            
            // Extract bed number from bed ID
            String bedNum = bed.bedId;
            if (bedNum.contains("-")) {
                bedNum = bedNum.substring(bedNum.lastIndexOf("-") + 1);
            }
            if (bedNum.length() > 3) {
                bedNum = bedNum.substring(0, 3);
            }
            
            Label bedLabel = new Label(bedNum);
            bedLabel.setStyle("-fx-font-size: 10;");
            
            bedContainer.getChildren().addAll(bedRect, bedLabel);
            bedGrid.add(bedContainer, col, row);
            
            col++;
            if (col >= 4) {  // 4 beds per row
                col = 0;
                row++;
            }
        }
        
        // Ward statistics
        int occupied = (int) beds.stream().filter(b -> b.isOccupied).count();
        Label statsLabel = new Label(String.format("Occupancy: %d/%d beds (%.1f%%)", 
            occupied, beds.size(), 
            beds.size() > 0 ? (occupied * 100.0 / beds.size()) : 0));
        statsLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #666;");
        
        wardBox.getChildren().addAll(titleLabel, bedGrid, statsLabel);
        
        return wardBox;
    }
    
    /**
     * Create bed rectangle with appropriate color
     */
    private Rectangle createBedRectangle(BedInfo bed) {
        Rectangle rect = new Rectangle(60, 50);
        rect.setArcWidth(5);
        rect.setArcHeight(5);
        rect.setStrokeWidth(2);
        rect.setStroke(Color.BLACK);
        
        // Set fill color based on occupancy
        updateBedColor(rect, bed);
        
        // Add mouse interactions
        rect.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                selectBed(rect, bed);
            } else if (event.getButton() == MouseButton.SECONDARY) {
                showBedContextMenu(rect, bed, event.getScreenX(), event.getScreenY());
            }
        });
        
        rect.setOnMouseEntered(e -> {
            rect.setScaleX(1.1);
            rect.setScaleY(1.1);
            showBedTooltip(rect, bed);
        });
        
        rect.setOnMouseExited(e -> {
            rect.setScaleX(1.0);
            rect.setScaleY(1.0);
        });
        
        return rect;
    }
    
    /**
     * Update bed color based on status
     */
 // Fix for updateBedColor method in BedManagementController
 // Replace your updateBedColor method with this:

 /**
  * Update bed color based on status
  */
    private void updateBedColor(Rectangle rect, BedInfo bed) {
        if (bed.isOccupied && bed.patientId != null) {
            // Check gender for color
            if ("M".equalsIgnoreCase(bed.patientGender) || "Male".equalsIgnoreCase(bed.patientGender)) {
                rect.setFill(Color.LIGHTBLUE);  // Male patient - BLUE
            } else if ("F".equalsIgnoreCase(bed.patientGender) || "Female".equalsIgnoreCase(bed.patientGender)) {
                rect.setFill(Color.PINK);  // Female patient - PINK
            } else {
                rect.setFill(Color.LIGHTGRAY);  // Unknown gender
            }
            
            // Override with yellow ONLY if patient needs isolation
            if (bed.needsIsolation) {
                rect.setFill(Color.YELLOW);  // ICU/Isolation
            }
            
            rect.setStroke(Color.BLACK);
        } else {
            rect.setFill(Color.WHITE);  // Available - WHITE
            rect.setStroke(Color.GREEN);
        }
    }

 // Also update your loadBedsFromDatabase to properly check needs_isolation:

    @FXML
    private void syncWithPatients() {
        System.out.println("Manual sync triggered...");
        
        try (Connection conn = dbConnection.getConnection()) {
            // Clear all bed assignments first
            String clearBeds = "UPDATE beds SET is_occupied = FALSE, patient_id = NULL";
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate(clearBeds);
                System.out.println("Cleared all bed assignments");
            }
            
            // Now update beds based on patient current_bed_id
            String updateBeds = """
                UPDATE beds b
                INNER JOIN patients p ON p.current_bed_id = b.bed_id
                SET b.is_occupied = TRUE,
                    b.patient_id = p.patient_id
                WHERE p.is_discharged = FALSE
            """;
            
            try (Statement stmt = conn.createStatement()) {
                int updated = stmt.executeUpdate(updateBeds);
                System.out.println("Synced " + updated + " beds with patients");
            }
            
            // Reload the display
            loadBedsFromDatabase();
            createWardVisualization();
            updateSummaryStats();
            
            showSuccess("Sync Complete", "Bed assignments synchronized with patient data");
            
        } catch (SQLException e) {
            showError("Sync Failed", "Failed to sync beds: " + e.getMessage());
        }
    }
    
 private void loadBedsFromDatabase() {
	    bedData.clear();
	    
	    System.out.println("\n=== LOADING BED DATA ===");
	    
	    // Step 1: Create all beds (empty by default)
	    String[] allBeds = {
	        "R1-B1", "R1-B2", "R1-B3", "R1-B4", "R1-B5", "R1-B6", 
	        "R1-B7", "R1-B8", "R1-B9", "R1-B10", "R1-B11", "R1-B12",
	        "R2-B1", "R2-B2", "R2-B3", "R2-B4", "R2-B5", "R2-B6", "R2-B7", "R2-B8",
	        "R8-B1", "R8-B2" // Include R8 beds since nad is in R8-B2
	    };
	    
	    // Initialize all beds as empty
	    for (String bedId : allBeds) {
	        BedInfo bed = new BedInfo();
	        bed.bedId = bedId;
	        
	        // Determine ward based on room number
	        if (bedId.startsWith("R1")) {
	            bed.wardId = "W1";
	        } else {
	            bed.wardId = "W2"; // R2 and R8 go to Ward 2
	        }
	        
	        bed.isOccupied = false;
	        bed.patientId = null;
	        bed.needsIsolation = false;
	        
	        bedData.put(bedId, bed);
	    }
	    
	    // Step 2: Query ONLY active patients with bed assignments
	    String patientQuery = """
	        SELECT 
	            patient_id,
	            COALESCE(name, CONCAT(first_name, ' ', last_name)) as patient_name,
	            gender,
	            current_bed_id,
	            COALESCE(medical_condition, medical_conditions) as condition,
	            COALESCE(needs_isolation, FALSE) as needs_isolation
	        FROM patients
	        WHERE is_discharged = FALSE 
	        AND current_bed_id IS NOT NULL
	    """;
	    
	    try (Connection conn = dbConnection.getConnection();
	         Statement stmt = conn.createStatement();
	         ResultSet rs = stmt.executeQuery(patientQuery)) {
	        
	        System.out.println("\nActive patients with beds:");
	        
	        while (rs.next()) {
	            String bedId = rs.getString("current_bed_id");
	            String patientId = rs.getString("patient_id");
	            String patientName = rs.getString("patient_name");
	            String gender = rs.getString("gender");
	            String condition = rs.getString("condition");
	            boolean needsIsolation = rs.getBoolean("needs_isolation");
	            
	            System.out.println(String.format("  %s -> Bed %s (%s, %s)", 
	                patientName, bedId, patientId, gender));
	            
	            // Update the bed with patient info
	            BedInfo bed = bedData.get(bedId);
	            if (bed == null) {
	                // Create bed if it doesn't exist
	                bed = new BedInfo();
	                bed.bedId = bedId;
	                bed.wardId = bedId.startsWith("R1") ? "W1" : "W2";
	                bedData.put(bedId, bed);
	            }
	            
	            bed.isOccupied = true;
	            bed.patientId = patientId;
	            bed.patientName = patientName;
	            bed.patientGender = gender;
	            bed.condition = condition;
	            bed.needsIsolation = needsIsolation;
	        }
	        
	    } catch (SQLException e) {
	        System.err.println("Error loading patient data: " + e.getMessage());
	        e.printStackTrace();
	    }
	    
	    // Step 3: Log summary
	    int occupiedCount = 0;
	    for (BedInfo bed : bedData.values()) {
	        if (bed.isOccupied) {
	            occupiedCount++;
	        }
	    }
	    
	    System.out.println("\nBed Summary:");
	    System.out.println("  Total beds: " + bedData.size());
	    System.out.println("  Occupied: " + occupiedCount);
	    System.out.println("  Available: " + (bedData.size() - occupiedCount));
	    System.out.println("=== END LOADING ===\n");
	    
	    LOGGER.info("Loaded " + bedData.size() + " beds, " + occupiedCount + " occupied");
	}
    /**
     * Select a bed
     */
    private void selectBed(Rectangle rect, BedInfo bed) {
        // Deselect previous bed
        if (selectedBed != null) {
            selectedBed.setStrokeWidth(2);
            selectedBed.setStroke(Color.BLACK);
        }
        
        // Select new bed
        selectedBed = rect;
        selectedBedId = bed.bedId;
        rect.setStrokeWidth(4);
        rect.setStroke(Color.BLUE);
        
        // Update bed info panel
        updateBedInfoPanel(bed);
    }
    
    /**
     * Update bed info panel
     */
    private void updateBedInfoPanel(BedInfo bed) {
        if (bedInfoPanel == null) return;
        
        bedInfoPanel.setVisible(true);
        
        if (selectedBedLabel != null) selectedBedLabel.setText("Bed: " + bed.bedId);
        if (selectedRoomLabel != null) selectedRoomLabel.setText("Room: " + bed.bedId.split("-")[0]);
        if (selectedWardLabel != null) {
            String wardName = bed.wardId.equals("W1") ? "Ward 1 - General" : 
                             bed.wardId.equals("W2") ? "Ward 2 - ICU" : "Ward " + bed.wardId;
            selectedWardLabel.setText(wardName);
        }
        
        if (bed.isOccupied) {
            if (selectedPatientLabel != null) {
                selectedPatientLabel.setText("Patient: " + bed.patientName);
                selectedPatientLabel.setVisible(true);
            }
            if (selectedConditionLabel != null) {
                selectedConditionLabel.setText("Condition: " + (bed.condition != null ? bed.condition : "N/A"));
                selectedConditionLabel.setVisible(true);
            }
            if (selectedAdmissionLabel != null) {
                selectedAdmissionLabel.setText("Patient ID: " + bed.patientId);
                selectedAdmissionLabel.setVisible(true);
            }
            
            if (admitButton != null) admitButton.setDisable(true);
            if (transferButton != null) transferButton.setDisable(false);
            if (dischargeButton != null) dischargeButton.setDisable(false);
            if (viewDetailsButton != null) viewDetailsButton.setDisable(false);
        } else {
            if (selectedPatientLabel != null) selectedPatientLabel.setVisible(false);
            if (selectedConditionLabel != null) selectedConditionLabel.setVisible(false);
            if (selectedAdmissionLabel != null) selectedAdmissionLabel.setVisible(false);
            
            if (admitButton != null) admitButton.setDisable(false);
            if (transferButton != null) transferButton.setDisable(true);
            if (dischargeButton != null) dischargeButton.setDisable(true);
            if (viewDetailsButton != null) viewDetailsButton.setDisable(true);
        }
    }
    
    /**
     * Show bed context menu
     */
    private void showBedContextMenu(Rectangle rect, BedInfo bed, double x, double y) {
        ContextMenu menu = new ContextMenu();
        
        if (bed.isOccupied) {
            MenuItem viewItem = new MenuItem("View Patient Details");
            viewItem.setOnAction(e -> showBedDetails(bed));
            
            MenuItem dischargeItem = new MenuItem("Discharge Patient");
            dischargeItem.setOnAction(e -> dischargePatient(bed));
            
            MenuItem transferItem = new MenuItem("Transfer Patient");
            transferItem.setOnAction(e -> transferPatient(bed));
            
            menu.getItems().addAll(viewItem, new SeparatorMenuItem(), dischargeItem, transferItem);
        } else {
            MenuItem admitItem = new MenuItem("Admit New Patient");
            admitItem.setOnAction(e -> admitPatientToBed(bed));
            
            menu.getItems().add(admitItem);
        }
        
        menu.show(rect, x, y);
    }
    
    /**
     * Show bed tooltip
     */
    private void showBedTooltip(Rectangle rect, BedInfo bed) {
        String tooltipText;
        if (bed.isOccupied) {
            tooltipText = String.format("Bed %s\nPatient: %s\nGender: %s\nCondition: %s",
                bed.bedId, bed.patientName, bed.patientGender,
                bed.condition != null ? bed.condition : "N/A");
        } else {
            tooltipText = "Bed " + bed.bedId + "\nAvailable";
        }
        
        Tooltip tooltip = new Tooltip(tooltipText);
        Tooltip.install(rect, tooltip);
    }
    
    /**
     * Show bed details
     */
    private void showBedDetails(BedInfo bed) {
        String title = "Bed " + bed.bedId + " Details";
        String content;
        
        if (bed.isOccupied) {
            content = String.format(
                "Ward: %s\n" +
                "Status: Occupied\n" +
                "Patient ID: %s\n" +
                "Patient Name: %s\n" +
                "Gender: %s\n" +
                "Medical Condition: %s\n" +
                "Needs Isolation: %s",
                bed.wardId.equals("W1") ? "Ward 1 - General" : "Ward 2 - ICU",
                bed.patientId,
                bed.patientName,
                bed.patientGender,
                bed.condition != null ? bed.condition : "N/A",
                bed.needsIsolation ? "Yes" : "No"
            );
        } else {
            content = String.format(
                "Ward: %s\n" +
                "Status: Available\n" +
                "Ready for patient admission",
                bed.wardId.equals("W1") ? "Ward 1 - General" : "Ward 2 - ICU"
            );
        }
        
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    /**
     * Admit patient action
     */
    @FXML
    private void admitPatient() {
        if (selectedBedId != null && bedData.containsKey(selectedBedId)) {
            admitPatientToBed(bedData.get(selectedBedId));
        }
    }
    
    /**
     * Admit patient to bed
     */
    private void admitPatientToBed(BedInfo bed) {
        // Create admission dialog
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Admit Patient to Bed " + bed.bedId);
        dialog.setHeaderText("Enter patient details:");
        
        // Create form
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(20));
        
        TextField firstNameField = new TextField();
        firstNameField.setPromptText("First Name");
        TextField lastNameField = new TextField();
        lastNameField.setPromptText("Last Name");
        TextField ageField = new TextField();
        ageField.setPromptText("Age");
        ComboBox<String> genderBox = new ComboBox<>();
        genderBox.getItems().addAll("M", "F", "Other");
        genderBox.setValue("M");
        TextArea conditionArea = new TextArea();
        conditionArea.setPromptText("Medical condition...");
        conditionArea.setPrefRowCount(3);
        CheckBox isolationCheck = new CheckBox("Needs Isolation");
        
        grid.add(new Label("First Name:"), 0, 0);
        grid.add(firstNameField, 1, 0);
        grid.add(new Label("Last Name:"), 0, 1);
        grid.add(lastNameField, 1, 1);
        grid.add(new Label("Age:"), 0, 2);
        grid.add(ageField, 1, 2);
        grid.add(new Label("Gender:"), 0, 3);
        grid.add(genderBox, 1, 3);
        grid.add(new Label("Condition:"), 0, 4);
        grid.add(conditionArea, 1, 4);
        grid.add(isolationCheck, 1, 5);
        
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        
        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                String firstName = firstNameField.getText().trim();
                String lastName = lastNameField.getText().trim();
                int age = Integer.parseInt(ageField.getText().trim());
                
                admitPatientToDatabase(bed.bedId, firstName, lastName, age,
                    genderBox.getValue(), conditionArea.getText(), 
                    isolationCheck.isSelected());
                
                refreshView();
                showSuccess("Patient Admitted", 
                    "Patient successfully admitted to bed " + bed.bedId);
            } catch (NumberFormatException e) {
                showError("Invalid Input", "Please enter a valid age");
            } catch (Exception e) {
                showError("Admission Failed", "Failed to admit patient: " + e.getMessage());
            }
        }
    }
    
    /**
     * Admit patient to database
     */
    private void admitPatientToDatabase(String bedId, String firstName, String lastName, 
                                       int age, String gender, String condition, 
                                       boolean isolation) throws SQLException {
        Connection conn = dbConnection.getConnection();
        conn.setAutoCommit(false);
        
        try {
            // Generate patient ID
            String patientId = "PAT" + System.currentTimeMillis() % 100000;
            
            // Insert patient with current_bed_id
            String insertPatient = """
                INSERT INTO patients (patient_id, first_name, last_name, age, gender, 
                                    medical_condition, needs_isolation, admission_date, 
                                    is_discharged, current_bed_id, name)
                VALUES (?, ?, ?, ?, ?, ?, ?, NOW(), FALSE, ?, ?)
            """;
            
            try (PreparedStatement stmt = conn.prepareStatement(insertPatient)) {
                stmt.setString(1, patientId);
                stmt.setString(2, firstName);
                stmt.setString(3, lastName);
                stmt.setInt(4, age);
                stmt.setString(5, gender);
                stmt.setString(6, condition);
                stmt.setBoolean(7, isolation);
                stmt.setString(8, bedId);  // Set current_bed_id
                stmt.setString(9, firstName + " " + lastName);  // Set name field
                stmt.executeUpdate();
            }
            
            // Update bed
            String updateBed = "UPDATE beds SET is_occupied = TRUE, patient_id = ? WHERE bed_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(updateBed)) {
                stmt.setString(1, patientId);
                stmt.setString(2, bedId);
                stmt.executeUpdate();
            }
            
            conn.commit();
            LOGGER.info("Admitted patient " + patientId + " to bed " + bedId);
            
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }
    
    /**
     * Transfer patient action
     */
    @FXML
    private void transferPatient() {
        if (selectedBedId != null && bedData.containsKey(selectedBedId)) {
            transferPatient(bedData.get(selectedBedId));
        }
    }
    
    /**
     * Transfer patient
     */
    private void transferPatient(BedInfo bed) {
        if (!bed.isOccupied || bed.patientId == null) {
            showError("No Patient", "This bed is not occupied");
            return;
        }
        
        // Get available beds
        List<String> availableBeds = new ArrayList<>();
        for (BedInfo b : bedData.values()) {
            if (!b.isOccupied && !b.bedId.equals(bed.bedId)) {
                availableBeds.add(b.bedId);
            }
        }
        
        if (availableBeds.isEmpty()) {
            showError("No Beds Available", "There are no available beds for transfer");
            return;
        }
        
        // Show transfer dialog
        ChoiceDialog<String> dialog = new ChoiceDialog<>(availableBeds.get(0), availableBeds);
        dialog.setTitle("Transfer Patient");
        dialog.setHeaderText("Transfer " + bed.patientName + " to another bed");
        dialog.setContentText("Select destination bed:");
        
        dialog.showAndWait().ifPresent(targetBed -> {
            try {
                transferPatientInDatabase(bed.bedId, targetBed, bed.patientId);
                refreshView();
                showSuccess("Transfer Complete", 
                    "Patient transferred from bed " + bed.bedId + " to bed " + targetBed);
            } catch (SQLException e) {
                showError("Transfer Failed", "Failed to transfer patient: " + e.getMessage());
            }
        });
    }
    
    /**
     * Transfer patient in database
     */
    private void transferPatientInDatabase(String fromBed, String toBed, String patientId) throws SQLException {
        Connection conn = dbConnection.getConnection();
        conn.setAutoCommit(false);
        
        try {
            // Update patient's current bed
            String updatePatient = "UPDATE patients SET current_bed_id = ? WHERE patient_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(updatePatient)) {
                stmt.setString(1, toBed);
                stmt.setString(2, patientId);
                stmt.executeUpdate();
            }
            
            // Clear source bed
            String clearSource = "UPDATE beds SET is_occupied = FALSE, patient_id = NULL WHERE bed_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(clearSource)) {
                stmt.setString(1, fromBed);
                stmt.executeUpdate();
            }
            
            // Update target bed
            String updateTarget = "UPDATE beds SET is_occupied = TRUE, patient_id = ? WHERE bed_id = ?";
            try (PreparedStatement stmt = conn.prepareStatement(updateTarget)) {
                stmt.setString(1, patientId);
                stmt.setString(2, toBed);
                stmt.executeUpdate();
            }
            
            conn.commit();
            LOGGER.info("Transferred patient " + patientId + " from bed " + fromBed + " to bed " + toBed);
            
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }
    
    /**
     * Discharge patient action
     */
    @FXML
    private void dischargePatient() {
        if (selectedBedId != null && bedData.containsKey(selectedBedId)) {
            dischargePatient(bedData.get(selectedBedId));
        }
    }
    
    /**
     * Discharge patient
     */
    private void dischargePatient(BedInfo bed) {
        if (!bed.isOccupied || bed.patientId == null) {
            showError("No Patient", "This bed is not occupied");
            return;
        }
        
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Discharge Patient");
        confirm.setContentText("Discharge patient " + bed.patientName + " from bed " + bed.bedId + "?");
        
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    dischargePatientFromDatabase(bed.bedId, bed.patientId);
                    refreshView();
                    showSuccess("Patient Discharged", "Patient successfully discharged");
                } catch (SQLException e) {
                    showError("Discharge Failed", "Failed to discharge patient: " + e.getMessage());
                }
            }
        });
    }
    
    /**
     * Discharge patient from database
     */
    private void dischargePatientFromDatabase(String bedId, String patientId) throws SQLException {
        Connection conn = dbConnection.getConnection();
        conn.setAutoCommit(false);
        
        try {
            // Update patient
            String updatePatient = """
                UPDATE patients 
                SET is_discharged = TRUE, 
                    discharge_date = NOW(),
                    current_bed_id = NULL
                WHERE patient_id = ?
            """;
            
            try (PreparedStatement stmt = conn.prepareStatement(updatePatient)) {
                stmt.setString(1, patientId);
                stmt.executeUpdate();
            }
            
            // Update bed
            String updateBed = """
                UPDATE beds 
                SET is_occupied = FALSE, patient_id = NULL 
                WHERE bed_id = ?
            """;
            
            try (PreparedStatement stmt = conn.prepareStatement(updateBed)) {
                stmt.setString(1, bedId);
                stmt.executeUpdate();
            }
            
            conn.commit();
            LOGGER.info("Discharged patient " + patientId + " from bed " + bedId);
            
        } catch (SQLException e) {
            conn.rollback();
            throw e;
        } finally {
            conn.setAutoCommit(true);
        }
    }
    
    /**
     * View patient details action
     */
    @FXML
    private void viewPatientDetails() {
        if (selectedBedId != null && bedData.containsKey(selectedBedId)) {
            showBedDetails(bedData.get(selectedBedId));
        }
    }
    
    /**
     * Refresh view
     */
    @FXML
    private void refreshView() {
        loadBedsFromDatabase();
        createWardVisualization();
        updateSummaryStats();
    }
    
    /**
     * Update summary statistics
     */
    private void updateSummaryStats() {
        int total = bedData.size();
        int occupied = (int) bedData.values().stream().filter(b -> b.isOccupied).count();
        int available = total - occupied;
        int isolation = (int) bedData.values().stream()
            .filter(b -> b.isOccupied && b.needsIsolation).count();
        int isolationTotal = (int) bedData.values().stream()
            .filter(b -> b.wardId.equals("W2")).count();  // Ward 2 is ICU
        double occupancyRate = total > 0 ? (double) occupied / total : 0;
        
        if (totalBedsLabel != null) totalBedsLabel.setText(String.valueOf(total));
        if (occupiedBedsLabel != null) occupiedBedsLabel.setText(String.valueOf(occupied));
        if (availableBedsLabel != null) availableBedsLabel.setText(String.valueOf(available));
        if (isolationBedsLabel != null) 
            isolationBedsLabel.setText(isolation + "/" + isolationTotal);
        if (occupancyRateLabel != null) 
            occupancyRateLabel.setText(String.format("%.1f%%", occupancyRate * 100));
        
        if (occupancyProgressBar != null) {
            occupancyProgressBar.setProgress(occupancyRate);
            
            if (occupancyRate > 0.9) {
                occupancyProgressBar.setStyle("-fx-accent: red;");
            } else if (occupancyRate > 0.75) {
                occupancyProgressBar.setStyle("-fx-accent: orange;");
            } else {
                occupancyProgressBar.setStyle("-fx-accent: green;");
            }
        }
    }
    
    /**
     * Apply filters
     */
    private void applyFilters() {
        // Implementation for filtering beds - could be added later
    }
    
    /**
     * Create legend
     */
    private void createLegend() {
        if (legendContainer == null) return;
        
        legendContainer.getChildren().clear();
        
        addLegendItem("Available", Color.WHITE);
        addLegendItem("Male Patient", Color.LIGHTBLUE);
        addLegendItem("Female Patient", Color.PINK);
        addLegendItem("ICU/Isolation", Color.YELLOW);
    }
    
    /**
     * Add legend item
     */
    private void addLegendItem(String label, Color color) {
        HBox item = new HBox(5);
        item.setAlignment(Pos.CENTER_LEFT);
        
        Rectangle rect = new Rectangle(20, 20);
        rect.setFill(color);
        rect.setStroke(Color.BLACK);
        rect.setStrokeWidth(1);
        
        Label text = new Label(label);
        
        item.getChildren().addAll(rect, text);
        legendContainer.getChildren().add(item);
    }
    
    /**
     * Setup auto-refresh
     */
    private void setupAutoRefresh() {
        javafx.animation.Timeline timeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(30),
                e -> refreshView()
            )
        );
        timeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        timeline.play();
    }
    
    /**
     * Show success message
     */
    private void showSuccess(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    /**
     * Show error message
     */
    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    /**
     * Inner class to hold bed information
     */
    private static class BedInfo {
        String bedId;
        String wardId;
        boolean isOccupied;
        String patientId;
        String patientName;
        String patientGender;
        String condition;
        boolean needsIsolation;
    }
}