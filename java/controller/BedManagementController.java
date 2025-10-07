// ============= BedManagementController.java =============
package com.rmit.healthcare.controller;

import com.rmit.healthcare.model.Staff;
import com.rmit.healthcare.model.User;
import com.rmit.healthcare.util.SessionManager;
import com.rmit.healthcare.service.ShiftManagementService;
import java.time.LocalDateTime;


import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import com.rmit.healthcare.model.*;
import com.rmit.healthcare.service.CareHome;
import com.rmit.healthcare.dao.*;
import com.rmit.healthcare.exception.*;
import com.rmit.healthcare.util.SessionManager;
import java.net.URL;
import java.sql.SQLException;
import java.util.*;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * Controller for bed management and ward visualization interface.
 * Design Decision: Visual representation of hospital beds with real-time occupancy.
 * Implements drag-and-drop bed transfers and visual status indicators.
 */
public class BedManagementController implements Initializable {
    private static final Logger LOGGER = Logger.getLogger(BedManagementController.class.getName());
    
    // FXML Components
    @FXML private ScrollPane wardScrollPane;
    @FXML private VBox wardContainer;
    @FXML private TabPane wardTabPane;
    
    // Summary Panel
    @FXML private Label totalBedsLabel;
    @FXML private Label occupiedBedsLabel;
    @FXML private Label availableBedsLabel;
    @FXML private Label isolationBedsLabel;
    @FXML private Label occupancyRateLabel;
    @FXML private ProgressBar occupancyProgressBar;
    
    // Filter Controls
    @FXML private ComboBox<String> wardFilterCombo;
    @FXML private CheckBox showEmptyOnlyCheck;
    @FXML private CheckBox showIsolationOnlyCheck;
    @FXML private TextField searchField;
    @FXML private Button refreshButton;
    
    // Selected Bed Info Panel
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
    
    // Legend
    @FXML private HBox legendBox;
    
    // Data
    private List<Ward> wards;
    private Map<String, BedView> bedViews;
    private BedView selectedBed;
    
    // Services and DAOs
    private CareHome careHome;
    private BedDAO bedDAO;
    private PatientDAO patientDAO;
    private Staff currentUser;
    
    // Refresh timer
    private javafx.animation.Timeline refreshTimeline;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        careHome = CareHome.getInstance();
        bedDAO = new BedDAO();
        patientDAO = new PatientDAO();
        currentUser = SessionManager.getInstance().getCurrentStaff();
        bedViews = new HashMap<>();
        
        setupFilters();
        loadWards();
        createWardVisualization();
        createLegend();
        updateSummary();
        setupAutoRefresh();
        configureAccessControl();
    }
    
    /**
     * Setup filters
     */
    private void setupFilters() {
        wardFilterCombo.setItems(FXCollections.observableArrayList(
            "All Wards", "Ward 1", "Ward 2"
        ));
        wardFilterCombo.setValue("All Wards");
        
        // Add filter listeners
        wardFilterCombo.setOnAction(e -> applyFilters());
        showEmptyOnlyCheck.setOnAction(e -> applyFilters());
        showIsolationOnlyCheck.setOnAction(e -> applyFilters());
        searchField.textProperty().addListener((obs, old, text) -> applyFilters());
    }
    
    /**
     * Load wards from database
     */
    private void loadWards() {
        try {
            wards = bedDAO.getWardsWithRooms();
            LOGGER.info("Loaded " + wards.size() + " wards");
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "Error loading wards", e);
            showAlert(Alert.AlertType.ERROR, "Database Error", 
                "Failed to load ward data: " + e.getMessage());
        }
    }
    
    /**
     * Create ward visualization
     */
    private void createWardVisualization() {
        wardContainer.getChildren().clear();
        bedViews.clear();
        
        if (wardTabPane != null) {
            wardTabPane.getTabs().clear();
            
            for (Ward ward : wards) {
                Tab wardTab = new Tab(ward.getWardName());
                ScrollPane scrollPane = new ScrollPane();
                VBox wardContent = createWardContent(ward);
                scrollPane.setContent(wardContent);
                scrollPane.setFitToWidth(true);
                wardTab.setContent(scrollPane);
                wardTabPane.getTabs().add(wardTab);
            }
        } else {
            // Single view mode
            for (Ward ward : wards) {
                VBox wardSection = createWardSection(ward);
                wardContainer.getChildren().add(wardSection);
            }
        }
    }
    
    /**
     * Create ward content
     */
    private VBox createWardContent(Ward ward) {
        VBox wardBox = new VBox(15);
        wardBox.setPadding(new Insets(15));
        wardBox.setStyle("-fx-background-color: #f5f5f5;");
        
        // Ward header
        HBox header = new HBox(20);
        header.setAlignment(Pos.CENTER_LEFT);
        
        Label wardTitle = new Label(ward.getWardName());
        wardTitle.setStyle("-fx-font-size: 18; -fx-font-weight: bold;");
        
        Label occupancyLabel = new Label(String.format("Occupancy: %d/%d (%.1f%%)",
            ward.getOccupiedBeds(), ward.getTotalBeds(),
            (double) ward.getOccupiedBeds() / ward.getTotalBeds() * 100));
        
        header.getChildren().addAll(wardTitle, occupancyLabel);
        wardBox.getChildren().add(header);
        
        // Room grid
        FlowPane roomGrid = new FlowPane(15, 15);
        roomGrid.setPrefWrapLength(900);
        
        for (Room room : ward.getRooms()) {
            VBox roomView = createRoomView(room);
            roomGrid.getChildren().add(roomView);
        }
        
        wardBox.getChildren().add(roomGrid);
        
        return wardBox;
    }
    
    /**
     * Create ward section for single view
     */
    private VBox createWardSection(Ward ward) {
        VBox section = createWardContent(ward);
        section.setStyle(section.getStyle() + "-fx-border-color: #ccc; -fx-border-width: 1;");
        VBox.setMargin(section, new Insets(10));
        return section;
    }
    
    /**
     * Create room view
     */
    private VBox createRoomView(Room room) {
        VBox roomBox = new VBox(5);
        roomBox.setPadding(new Insets(10));
        roomBox.setAlignment(Pos.CENTER);
        roomBox.setStyle("-fx-background-color: white; -fx-border-color: #ddd; " +
                         "-fx-border-radius: 5; -fx-background-radius: 5;");
        roomBox.setPrefWidth(180);
        
        // Room header
        Label roomLabel = new Label("Room " + room.getRoomId());
        roomLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14;");
        
        if (room.isIsolationRoom()) {
            roomLabel.setText(roomLabel.getText() + " (ISO)");
            roomLabel.setStyle(roomLabel.getStyle() + "-fx-text-fill: red;");
        }
        
        roomBox.getChildren().add(roomLabel);
        
        // Bed grid
        GridPane bedGrid = new GridPane();
        bedGrid.setHgap(5);
        bedGrid.setVgap(5);
        bedGrid.setAlignment(Pos.CENTER);
        
        int bedIndex = 0;
        for (Bed bed : room.getBeds()) {
            BedView bedView = createBedView(bed);
            bedViews.put(bed.getBedId(), bedView);
            
            int row = bedIndex / 2;
            int col = bedIndex % 2;
            bedGrid.add(bedView, col, row);
            bedIndex++;
        }
        
        roomBox.getChildren().add(bedGrid);
        
        // Room statistics
        Label statsLabel = new Label(String.format("%d/%d beds occupied",
            room.getOccupiedCount(), room.getCapacity()));
        statsLabel.setStyle("-fx-font-size: 11; -fx-text-fill: #666;");
        roomBox.getChildren().add(statsLabel);
        
        return roomBox;
    }
    
    /**
     * Create bed view
     */
    private BedView createBedView(Bed bed) {
        BedView bedView = new BedView(bed);
        
        bedView.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                selectBed(bedView);
            } else if (event.getButton() == MouseButton.SECONDARY) {
                showBedContextMenu(bedView, event);
            }
        });
        
        bedView.setOnMouseEntered(e -> bedView.setScaleX(1.1));
        bedView.setOnMouseExited(e -> bedView.setScaleX(1.0));
        
        return bedView;
    }
    
    /**
     * Select bed
     */
    private void selectBed(BedView bedView) {
        // Deselect previous
        if (selectedBed != null) {
            selectedBed.setSelected(false);
        }
        
        selectedBed = bedView;
        selectedBed.setSelected(true);
        
        showBedInfo(bedView.getBed());
        updateButtonStates();
    }
    
    /**
     * Show bed information
     */
    private void showBedInfo(Bed bed) {
        bedInfoPanel.setVisible(true);
        
        selectedBedLabel.setText("Bed: " + bed.getBedId());
        selectedRoomLabel.setText("Room: " + bed.getRoomId());
        selectedWardLabel.setText("Ward: " + bed.getWardId());
        
        if (bed.isOccupied() && bed.getOccupant() != null) {
            Patient patient = bed.getOccupant();
            selectedPatientLabel.setText("Patient: " + patient.getName());
            selectedConditionLabel.setText("Condition: " + patient.getMedicalCondition());
            selectedAdmissionLabel.setText("Admitted: " + 
                new java.text.SimpleDateFormat("yyyy-MM-dd").format(patient.getAdmissionDate()));
            
            selectedPatientLabel.setVisible(true);
            selectedConditionLabel.setVisible(true);
            selectedAdmissionLabel.setVisible(true);
        } else {
            selectedPatientLabel.setVisible(false);
            selectedConditionLabel.setVisible(false);
            selectedAdmissionLabel.setVisible(false);
        }
    }
    
    /**
     * Show bed context menu
     */
    private void showBedContextMenu(BedView bedView, MouseEvent event) {
        ContextMenu contextMenu = new ContextMenu();
        Bed bed = bedView.getBed();
        
        if (bed.isOccupied()) {
            MenuItem viewPatient = new MenuItem("View Patient Details");
            viewPatient.setOnAction(e -> viewPatientDetails(bed.getOccupant()));
            
            MenuItem transferPatient = new MenuItem("Transfer Patient");
            transferPatient.setOnAction(e -> transferPatient(bed.getOccupant()));
            
            MenuItem dischargePatient = new MenuItem("Discharge Patient");
            dischargePatient.setOnAction(e -> dischargePatient(bed.getOccupant()));
            
            contextMenu.getItems().addAll(viewPatient, transferPatient, dischargePatient);
        } else {
            MenuItem admitPatient = new MenuItem("Admit Patient");
            admitPatient.setOnAction(e -> admitPatientToBed(bed));
            
            MenuItem markUnavailable = new MenuItem("Mark as Unavailable");
            markUnavailable.setOnAction(e -> markBedUnavailable(bed));
            
            contextMenu.getItems().addAll(admitPatient, markUnavailable);
        }
        
        contextMenu.show(bedView, event.getScreenX(), event.getScreenY());
    }
    
    /**
     * Update button states
     */
    private void updateButtonStates() {
        if (selectedBed == null) {
            admitButton.setDisable(true);
            transferButton.setDisable(true);
            dischargeButton.setDisable(true);
            viewDetailsButton.setDisable(true);
        } else {
            Bed bed = selectedBed.getBed();
            boolean isOccupied = bed.isOccupied();
            
            admitButton.setDisable(isOccupied || !bed.isAvailable());
            transferButton.setDisable(!isOccupied);
            dischargeButton.setDisable(!isOccupied);
            viewDetailsButton.setDisable(!isOccupied);
        }
    }
    
    /**
     * Create legend
     */
    private void createLegend() {
        if (legendBox == null) return;
        
        legendBox.setSpacing(15);
        legendBox.setAlignment(Pos.CENTER);
        
        addLegendItem(legendBox, Color.WHITE, "Available");
        addLegendItem(legendBox, Color.LIGHTBLUE, "Male Patient");
        addLegendItem(legendBox, Color.PINK, "Female Patient");
        addLegendItem(legendBox, Color.YELLOW, "Isolation");
        addLegendItem(legendBox, Color.GRAY, "Unavailable");
    }
    
    /**
     * Add legend item
     */
    private void addLegendItem(HBox container, Color color, String label) {
        HBox item = new HBox(5);
        item.setAlignment(Pos.CENTER_LEFT);
        
        Rectangle rect = new Rectangle(20, 20);
        rect.setFill(color);
        rect.setStroke(Color.BLACK);
        rect.setStrokeWidth(1);
        
        Label text = new Label(label);
        
        item.getChildren().addAll(rect, text);
        container.getChildren().add(item);
    }
    
    /**
     * Update summary statistics
     */
    private void updateSummary() {
        int totalBeds = 0;
        int occupiedBeds = 0;
        int isolationBeds = 0;
        int availableIsolation = 0;
        
        for (Ward ward : wards) {
            totalBeds += ward.getTotalBeds();
            occupiedBeds += ward.getOccupiedBeds();
            
            for (Room room : ward.getRooms()) {
                if (room.isIsolationRoom()) {
                    isolationBeds += room.getCapacity();
                    availableIsolation += room.getCapacity() - room.getOccupiedCount();
                }
            }
        }
        
        int availableBeds = totalBeds - occupiedBeds;
        double occupancyRate = totalBeds > 0 ? (double) occupiedBeds / totalBeds : 0;
        
        totalBedsLabel.setText(String.valueOf(totalBeds));
        occupiedBedsLabel.setText(String.valueOf(occupiedBeds));
        availableBedsLabel.setText(String.valueOf(availableBeds));
        isolationBedsLabel.setText(availableIsolation + "/" + isolationBeds);
        occupancyRateLabel.setText(String.format("%.1f%%", occupancyRate * 100));
        occupancyProgressBar.setProgress(occupancyRate);
        
        // Color code occupancy bar
        if (occupancyRate > 0.9) {
            occupancyProgressBar.setStyle("-fx-accent: red;");
        } else if (occupancyRate > 0.75) {
            occupancyProgressBar.setStyle("-fx-accent: orange;");
        } else {
            occupancyProgressBar.setStyle("-fx-accent: green;");
        }
    }
    
    /**
     * Apply filters
     */
    private void applyFilters() {
        String wardFilter = wardFilterCombo.getValue();
        boolean emptyOnly = showEmptyOnlyCheck.isSelected();
        boolean isolationOnly = showIsolationOnlyCheck.isSelected();
        String searchText = searchField.getText().toLowerCase();
        
        for (Map.Entry<String, BedView> entry : bedViews.entrySet()) {
            BedView bedView = entry.getValue();
            Bed bed = bedView.getBed();
            boolean visible = true;
            
            // Ward filter
            if (!wardFilter.equals("All Wards")) {
                String wardNum = wardFilter.replace("Ward ", "");
                if (!bed.getWardId().contains(wardNum)) {
                    visible = false;
                }
            }
            
            // Empty only filter
            if (emptyOnly && bed.isOccupied()) {
                visible = false;
            }
            
            // Isolation only filter
            if (isolationOnly) {
                // Check if bed is in isolation room
                boolean isIsolation = bed.getRoomId().matches(".*R[167].*|.*R12.*");
                if (!isIsolation) {
                    visible = false;
                }
            }
            
            // Search filter
            if (!searchText.isEmpty() && bed.isOccupied() && bed.getOccupant() != null) {
                Patient patient = bed.getOccupant();
                if (!patient.getName().toLowerCase().contains(searchText) &&
                    !patient.getId().toLowerCase().contains(searchText)) {
                    visible = false;
                }
            }
            
            bedView.setVisible(visible);
            bedView.setManaged(visible);
        }
    }
    
    /**
     * Refresh view
     */
    @FXML
    private void refreshView() {
        loadWards();
        createWardVisualization();
        updateSummary();
    }
    
    /**
     * Setup auto-refresh
     */
    private void setupAutoRefresh() {
        refreshTimeline = new javafx.animation.Timeline(
            new javafx.animation.KeyFrame(
                javafx.util.Duration.seconds(30),
                e -> refreshView()
            )
        );
        refreshTimeline.setCycleCount(javafx.animation.Animation.INDEFINITE);
        refreshTimeline.play();
    }
    
    /**
     * Configure access control
     */
    private void configureAccessControl() {
        if (currentUser instanceof Doctor) {
            admitButton.setDisable(true);
            dischargeButton.setDisable(true);
            transferButton.setDisable(true);
        } else if (currentUser instanceof Nurse) {
            admitButton.setDisable(true);
            dischargeButton.setDisable(true);
        } else if (!(currentUser instanceof Manager)) {
            admitButton.setDisable(true);
            dischargeButton.setDisable(true);
            transferButton.setDisable(true);
        }
    }
    
    /**
     * Admit patient to selected bed
     */
    @FXML
    private void admitPatient() {
        if (selectedBed == null) return;
        admitPatientToBed(selectedBed.getBed());
    }
    
    /**
     * Admit patient to specific bed
     */
    private void admitPatientToBed(Bed bed) {
        // Implementation similar to PatientController.admitPatient()
        // but with pre-selected bed
    	  if (!(currentUser instanceof Manager)) {
    	        try {
    	            if (!ShiftManagementService.getInstance().isStaffOnShift(
    	                    currentUser.getId(), LocalDateTime.now())) {
    	                showAlert(Alert.AlertType.ERROR, "Not on Shift", 
    	                    "You must be on shift to admit patients");
    	                return;
    	            }
    	        } catch (SQLException e) {
    	            LOGGER.log(Level.WARNING, "Error checking shift status", e);
    	        }
    	    }
    	  
        showAlert(Alert.AlertType.INFORMATION, "Admit Patient", 
            "Admitting patient to bed " + bed.getBedId());
        refreshView();
    }
    
    /**
     * Transfer selected patient
     */
    @FXML
    private void transferPatient() {
        if (selectedBed == null || !selectedBed.getBed().isOccupied()) return;
        transferPatient(selectedBed.getBed().getOccupant());
    }
    
    /**
     * Transfer patient
     */
    private void transferPatient(Patient patient) {
        // Implementation for patient transfer
    	
    	  if (!(currentUser instanceof Manager)) {
    	        try {
    	            if (!ShiftManagementService.getInstance().isStaffOnShift(
    	                    currentUser.getId(), LocalDateTime.now())) {
    	                showAlert(Alert.AlertType.ERROR, "Not on Shift", 
    	                    "You must be on shift to admit patients");
    	                return;
    	            }
    	        } catch (SQLException e) {
    	            LOGGER.log(Level.WARNING, "Error checking shift status", e);
    	        }
    	    }
    	
        showAlert(Alert.AlertType.INFORMATION, "Transfer Patient", 
            "Transferring patient " + patient.getName());
        refreshView();
    }
    
    /**
     * Discharge selected patient
     */
    @FXML
    private void dischargePatient() {
        if (selectedBed == null || !selectedBed.getBed().isOccupied()) return;
        dischargePatient(selectedBed.getBed().getOccupant());
    }
    
    /**
     * Discharge patient
     */
    private void dischargePatient(Patient patient) {
        try {
            careHome.dischargePatient(patient.getId());
            refreshView();
            showAlert(Alert.AlertType.INFORMATION, "Success", 
                "Patient discharged successfully!");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error discharging patient", e);
            showAlert(Alert.AlertType.ERROR, "Error", 
                "Failed to discharge patient: " + e.getMessage());
        }
    }
    
    /**
     * View patient details
     */
    @FXML
    private void viewPatientDetails() {
        if (selectedBed == null || !selectedBed.getBed().isOccupied()) return;
        viewPatientDetails(selectedBed.getBed().getOccupant());
    }
    
    /**
     * View patient details
     */
    private void viewPatientDetails(Patient patient) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Patient Details");
        alert.setHeaderText(patient.getName());
        alert.setContentText("ID: " + patient.getId() + "\n" +
                           "Age: " + patient.getAge() + "\n" +
                           "Condition: " + patient.getMedicalCondition());
        alert.showAndWait();
    }
    
    /**
     * Mark bed as unavailable
     */
    private void markBedUnavailable(Bed bed) {
        bed.setAvailable(false);
        refreshView();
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
    
    /**
     * Custom BedView component
     */
    private class BedView extends VBox {
        private Bed bed;
        private Rectangle bedRect;
        private Label bedLabel;
        private boolean selected;
        
        public BedView(Bed bed) {
            this.bed = bed;
            this.selected = false;
            
            setAlignment(Pos.CENTER);
            setSpacing(2);
            setPadding(new Insets(5));
            
            // Bed rectangle
            bedRect = new Rectangle(50, 40);
            updateBedColor();
            bedRect.setStrokeWidth(2);
            bedRect.setArcWidth(5);
            bedRect.setArcHeight(5);
            
            // Bed label
            String bedNum = bed.getBedId().substring(bed.getBedId().lastIndexOf("-") + 1);
            bedLabel = new Label(bedNum);
            bedLabel.setStyle("-fx-font-size: 10;");
            
            getChildren().addAll(bedRect, bedLabel);
            
            // Tooltip
            if (bed.isOccupied() && bed.getOccupant() != null) {
                Tooltip tooltip = new Tooltip(
                    "Patient: " + bed.getOccupant().getName() + "\n" +
                    "Condition: " + bed.getOccupant().getMedicalCondition()
                );
                Tooltip.install(this, tooltip);
            }
        }
        
        private void updateBedColor() {
            if (bed.isOccupied() && bed.getOccupant() != null) {
                Patient patient = bed.getOccupant();
                if (patient.needsIsolation()) {
                    bedRect.setFill(Color.YELLOW);
                } else if (patient.getGender().equals("M")) {
                    bedRect.setFill(Color.LIGHTBLUE);
                } else {
                    bedRect.setFill(Color.PINK);
                }
                bedRect.setStroke(Color.BLACK);
            } else if (!bed.isAvailable()) {
                bedRect.setFill(Color.GRAY);
                bedRect.setStroke(Color.DARKGRAY);
            } else {
                bedRect.setFill(Color.WHITE);
                bedRect.setStroke(Color.GREEN);
            }
        }
        
        public void setSelected(boolean selected) {
            this.selected = selected;
            if (selected) {
                bedRect.setStroke(Color.BLUE);
                bedRect.setStrokeWidth(3);
                setStyle("-fx-background-color: #e3f2fd;");
            } else {
                updateBedColor();
                bedRect.setStrokeWidth(2);
                setStyle("");
            }
        }
        
        public Bed getBed() {
            return bed;
        }
    }
}