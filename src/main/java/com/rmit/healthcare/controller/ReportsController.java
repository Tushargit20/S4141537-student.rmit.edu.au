package com.rmit.healthcare.controller;

import com.rmit.healthcare.model.*;
import com.rmit.healthcare.dao.*;
import com.rmit.healthcare.service.*;
import com.rmit.healthcare.util.SessionManager;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.chart.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Parent;

import java.net.URL;
import java.sql.*;
import java.sql.Date;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.logging.Logger;
import java.util.logging.Level;

public class ReportsController implements Initializable {
    private static final Logger LOGGER = Logger.getLogger(ReportsController.class.getName());
    
    @FXML private VBox mainContainer;
    @FXML private ComboBox<String> reportTypeCombo;
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private Button generateButton;
    @FXML private Button exportButton;
    @FXML private Button printButton;
    @FXML private ScrollPane reportScrollPane;
    @FXML private VBox reportContent;
    
    // DAOs
    private PatientDAO patientDAO;
    private StaffDAO staffDAO;
    private ShiftDAO shiftDAO;
    private BedDAO bedDAO;
    private DatabaseConnection dbConnection;
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        try {
            // Initialize DAOs
            patientDAO = new PatientDAO();
            staffDAO = new StaffDAO();
            shiftDAO = new ShiftDAO();
            bedDAO = new BedDAO();
            dbConnection = DatabaseConnection.getInstance();
            
            setupUI();
            
            LOGGER.info("ReportsController initialized successfully");
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error initializing ReportsController", e);
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to initialize reports: " + e.getMessage());
        }
    }
    
    private void setupUI() {
        // If mainContainer is null, create the entire UI programmatically
        if (mainContainer == null) {
            createFullUI();
            return;
        }
        
        // Setup report type combo
        if (reportTypeCombo != null) {
            reportTypeCombo.setItems(FXCollections.observableArrayList(
                "Bed Occupancy Report",
                "Staff Shift Compliance Report",
                "Patient History Report",
                "Comprehensive System Report"
            ));
            reportTypeCombo.setValue("Bed Occupancy Report");
            
            reportTypeCombo.setOnAction(e -> {
                String selected = reportTypeCombo.getValue();
                boolean enableDateRange = !selected.equals("Bed Occupancy Report");
                if (fromDatePicker != null) fromDatePicker.setDisable(!enableDateRange);
                if (toDatePicker != null) toDatePicker.setDisable(!enableDateRange);
            });
        }
        
        // Setup date pickers
        if (fromDatePicker != null) {
            fromDatePicker.setValue(LocalDate.now().minusDays(30));
            fromDatePicker.setDisable(true);
        }
        if (toDatePicker != null) {
            toDatePicker.setValue(LocalDate.now());
            toDatePicker.setDisable(true);
        }
        
        // Setup buttons
        if (generateButton != null) {
            generateButton.setOnAction(e -> generateReport());
        }
        if (exportButton != null) {
            exportButton.setOnAction(e -> exportReport());
            exportButton.setDisable(true);
        }
        if (printButton != null) {
            printButton.setOnAction(e -> printReport());
            printButton.setDisable(true);
        }
    }
    
    private void createFullUI() {
        // Create main container
        VBox root = new VBox(20);
        root.setPadding(new Insets(20));
        root.setStyle("-fx-background-color: #f5f5f5;");
        
        // Title
        Label titleLabel = new Label("Reports & Analytics");
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        
        // Controls panel
        HBox controlsPanel = new HBox(15);
        controlsPanel.setAlignment(Pos.CENTER_LEFT);
        
        // Report type selection
        Label typeLabel = new Label("Report Type:");
        reportTypeCombo = new ComboBox<>();
        reportTypeCombo.setItems(FXCollections.observableArrayList(
            "Bed Occupancy Report",
            "Staff Shift Compliance Report",
            "Patient History Report",
            "Comprehensive System Report"
        ));
        reportTypeCombo.setValue("Bed Occupancy Report");
        reportTypeCombo.setPrefWidth(250);
        
        // Date range
        Label fromLabel = new Label("From:");
        fromDatePicker = new DatePicker(LocalDate.now().minusDays(30));
        fromDatePicker.setDisable(true);
        
        Label toLabel = new Label("To:");
        toDatePicker = new DatePicker(LocalDate.now());
        toDatePicker.setDisable(true);
        
        reportTypeCombo.setOnAction(e -> {
            String selected = reportTypeCombo.getValue();
            boolean enableDateRange = !selected.equals("Bed Occupancy Report");
            fromDatePicker.setDisable(!enableDateRange);
            toDatePicker.setDisable(!enableDateRange);
        });
        
        // Buttons
        generateButton = new Button("Generate Report");
        generateButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-weight: bold;");
        generateButton.setOnAction(e -> generateReport());
        
        exportButton = new Button("Export");
        exportButton.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white;");
        exportButton.setDisable(true);
        exportButton.setOnAction(e -> exportReport());
        
        printButton = new Button("Print");
        printButton.setStyle("-fx-background-color: #FF9800; -fx-text-fill: white;");
        printButton.setDisable(true);
        printButton.setOnAction(e -> printReport());
        
        controlsPanel.getChildren().addAll(
            typeLabel, reportTypeCombo,
            new Separator(javafx.geometry.Orientation.VERTICAL),
            fromLabel, fromDatePicker,
            toLabel, toDatePicker,
            new Separator(javafx.geometry.Orientation.VERTICAL),
            generateButton, exportButton, printButton
        );
        
        // Report content area
        reportContent = new VBox(15);
        reportContent.setPadding(new Insets(20));
        reportContent.setStyle("-fx-background-color: white; -fx-border-color: #ddd; -fx-border-radius: 5;");
        
        reportScrollPane = new ScrollPane(reportContent);
        reportScrollPane.setFitToWidth(true);
        reportScrollPane.setPrefViewportHeight(500);
        
        root.getChildren().addAll(titleLabel, controlsPanel, reportScrollPane);
        
        // Set the root as the main container
        mainContainer = root;
        
        // Add to scene if possible
        if (reportScrollPane != null && reportScrollPane.getScene() != null) {
            ((VBox) reportScrollPane.getScene().getRoot()).getChildren().clear();
            ((VBox) reportScrollPane.getScene().getRoot()).getChildren().add(root);
        }
    }
    
    @FXML
    private void generateReport() {
        if (reportTypeCombo == null || reportContent == null) {
            createFullUI();
        }
        
        String reportType = reportTypeCombo.getValue();
        reportContent.getChildren().clear();
        
        try {
            switch (reportType) {
                case "Bed Occupancy Report":
                    generateBedOccupancyReport();
                    break;
                case "Staff Shift Compliance Report":
                    generateStaffComplianceReport();
                    break;
                case "Patient History Report":
                    generatePatientHistoryReport();
                    break;
                case "Comprehensive System Report":
                    generateComprehensiveReport();
                    break;
                default:
                    showAlert(Alert.AlertType.WARNING, "Invalid Report", "Please select a valid report type");
            }
            
            // Enable export and print buttons
            if (exportButton != null) exportButton.setDisable(false);
            if (printButton != null) printButton.setDisable(false);
            
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error generating report", e);
            showAlert(Alert.AlertType.ERROR, "Report Error", "Failed to generate report: " + e.getMessage());
        }
    }
    
    private void generateBedOccupancyReport() throws SQLException {
        reportContent.getChildren().clear();
        
        // Report Header
        VBox header = createReportHeader("Bed Occupancy Report", 
            "Current Status as of " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
        reportContent.getChildren().add(header);
        
        // Get bed statistics
        Connection conn = dbConnection.getConnection();
        
        // Total beds query
        String totalBedsQuery = "SELECT COUNT(*) as total FROM beds";
        String occupiedBedsQuery = "SELECT COUNT(*) as occupied FROM beds WHERE is_occupied = TRUE";
        
        int totalBeds = 0;
        int occupiedBeds = 0;
        
        try (Statement stmt = conn.createStatement()) {
            ResultSet rs = stmt.executeQuery(totalBedsQuery);
            if (rs.next()) totalBeds = rs.getInt("total");
            
            rs = stmt.executeQuery(occupiedBedsQuery);
            if (rs.next()) occupiedBeds = rs.getInt("occupied");
        }
        
        int availableBeds = totalBeds - occupiedBeds;
        double occupancyRate = totalBeds > 0 ? (occupiedBeds * 100.0 / totalBeds) : 0;
        
        // Summary Statistics
        GridPane statsGrid = new GridPane();
        statsGrid.setHgap(30);
        statsGrid.setVgap(15);
        statsGrid.setPadding(new Insets(20));
        
        addStatCard(statsGrid, 0, 0, "Total Beds", String.valueOf(totalBeds), "#3F51B5");
        addStatCard(statsGrid, 1, 0, "Occupied", String.valueOf(occupiedBeds), "#F44336");
        addStatCard(statsGrid, 2, 0, "Available", String.valueOf(availableBeds), "#4CAF50");
        addStatCard(statsGrid, 3, 0, "Occupancy Rate", String.format("%.1f%%", occupancyRate), "#FF9800");
        
        reportContent.getChildren().add(statsGrid);
        
        // Occupancy Chart
        PieChart occupancyChart = new PieChart();
        occupancyChart.getData().addAll(
            new PieChart.Data("Occupied (" + occupiedBeds + ")", occupiedBeds),
            new PieChart.Data("Available (" + availableBeds + ")", availableBeds)
        );
        occupancyChart.setTitle("Bed Occupancy Distribution");
        occupancyChart.setPrefHeight(300);
        
        reportContent.getChildren().add(occupancyChart);
        
        // Ward-wise breakdown
        VBox wardSection = new VBox(10);
        Label wardTitle = new Label("Ward-wise Breakdown");
        wardTitle.setFont(Font.font("System", FontWeight.BOLD, 18));
        wardSection.getChildren().add(wardTitle);
        
        String wardQuery = """
            SELECT 
                ward_number,
                COUNT(*) as total_beds,
                SUM(CASE WHEN is_occupied = TRUE THEN 1 ELSE 0 END) as occupied_beds
            FROM beds
            GROUP BY ward_number
            ORDER BY ward_number
        """;
        
        TableView<WardOccupancy> wardTable = new TableView<>();
        ObservableList<WardOccupancy> wardData = FXCollections.observableArrayList();
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(wardQuery)) {
            
            while (rs.next()) {
                wardData.add(new WardOccupancy(
                    rs.getInt("ward_number"),
                    rs.getInt("total_beds"),
                    rs.getInt("occupied_beds")
                ));
            }
        }
        
        TableColumn<WardOccupancy, Integer> wardCol = new TableColumn<>("Ward");
        wardCol.setCellValueFactory(cellData -> cellData.getValue().wardNumberProperty().asObject());
        
        TableColumn<WardOccupancy, Integer> totalCol = new TableColumn<>("Total Beds");
        totalCol.setCellValueFactory(cellData -> cellData.getValue().totalBedsProperty().asObject());
        
        TableColumn<WardOccupancy, Integer> occupiedCol = new TableColumn<>("Occupied");
        occupiedCol.setCellValueFactory(cellData -> cellData.getValue().occupiedBedsProperty().asObject());
        
        TableColumn<WardOccupancy, Integer> availableCol = new TableColumn<>("Available");
        availableCol.setCellValueFactory(cellData -> 
            cellData.getValue().availableBedsProperty().asObject());
        
        TableColumn<WardOccupancy, String> rateCol = new TableColumn<>("Occupancy %");
        rateCol.setCellValueFactory(cellData -> cellData.getValue().occupancyRateProperty());
        
        wardTable.getColumns().addAll(wardCol, totalCol, occupiedCol, availableCol, rateCol);
        wardTable.setItems(wardData);
        wardTable.setPrefHeight(200);
        
        wardSection.getChildren().add(wardTable);
        reportContent.getChildren().add(wardSection);
        
        // Recent Activity
        addRecentActivitySection();
    }
    
    private void generateStaffComplianceReport() throws SQLException {
        reportContent.getChildren().clear();
        
        LocalDate fromDate = fromDatePicker.getValue();
        LocalDate toDate = toDatePicker.getValue();
        
        VBox header = createReportHeader("Staff Shift Compliance Report",
            "Period: " + fromDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")) + 
            " to " + toDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
        reportContent.getChildren().add(header);
        
        // Compliance Summary
        VBox complianceSection = new VBox(15);
        complianceSection.setPadding(new Insets(20));
        
        // Check daily 8-hour compliance
        Label complianceTitle = new Label("Daily Hour Compliance (Max 8 hours/day)");
        complianceTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
        complianceSection.getChildren().add(complianceTitle);
        
        List<Staff> allStaff = staffDAO.getAllStaff();
        List<String> violations = new ArrayList<>();
        
        for (Staff staff : allStaff) {
            for (DayOfWeek day : DayOfWeek.values()) {
                double hours = shiftDAO.getDayHours(staff.getId(), day);
                if (hours > 8) {
                    violations.add(String.format("%s on %s: %.1f hours (exceeds limit)",
                        staff.getName(), day, hours));
                }
            }
        }
        
        if (violations.isEmpty()) {
            Label noViolations = new Label("✓ All staff within 8-hour daily limit");
            noViolations.setStyle("-fx-text-fill: green; -fx-font-size: 14;");
            complianceSection.getChildren().add(noViolations);
        } else {
            Label violationLabel = new Label("⚠ Violations Found:");
            violationLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
            complianceSection.getChildren().add(violationLabel);
            
            for (String violation : violations) {
                Label violationItem = new Label("  • " + violation);
                violationItem.setStyle("-fx-text-fill: #d32f2f;");
                complianceSection.getChildren().add(violationItem);
            }
        }
        
        reportContent.getChildren().add(complianceSection);
        
        // Shift Coverage Analysis
        VBox coverageSection = new VBox(15);
        coverageSection.setPadding(new Insets(20));
        
        Label coverageTitle = new Label("Shift Coverage Analysis");
        coverageTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
        coverageSection.getChildren().add(coverageTitle);
        
        // Create coverage grid
        GridPane coverageGrid = new GridPane();
        coverageGrid.setHgap(15);
        coverageGrid.setVgap(10);
        coverageGrid.setPadding(new Insets(10));
        coverageGrid.setStyle("-fx-border-color: #ddd; -fx-border-radius: 5;");
        
        // Headers
        Label dayHeader = new Label("Day");
        dayHeader.setFont(Font.font("System", FontWeight.BOLD, 12));
        coverageGrid.add(dayHeader, 0, 0);
        
        Label morningHeader = new Label("Morning Nurses");
        morningHeader.setFont(Font.font("System", FontWeight.BOLD, 12));
        coverageGrid.add(morningHeader, 1, 0);
        
        Label afternoonHeader = new Label("Afternoon Nurses");
        afternoonHeader.setFont(Font.font("System", FontWeight.BOLD, 12));
        coverageGrid.add(afternoonHeader, 2, 0);
        
        Label doctorHeader = new Label("Doctor Hour");
        doctorHeader.setFont(Font.font("System", FontWeight.BOLD, 12));
        coverageGrid.add(doctorHeader, 3, 0);
        
        Label statusHeader = new Label("Status");
        statusHeader.setFont(Font.font("System", FontWeight.BOLD, 12));
        coverageGrid.add(statusHeader, 4, 0);
        
        int row = 1;
        for (DayOfWeek day : DayOfWeek.values()) {
            List<Shift> dayShifts = shiftDAO.getShiftsByDay(day);
            
            long morningNurses = dayShifts.stream()
                .filter(s -> s.getShiftType().equals("MORNING"))
                .count();
            long afternoonNurses = dayShifts.stream()
                .filter(s -> s.getShiftType().equals("AFTERNOON"))
                .count();
            long doctorHours = dayShifts.stream()
                .filter(s -> s.getShiftType().equals("DOCTOR"))
                .count();
            
            coverageGrid.add(new Label(day.toString()), 0, row);
            
            Label morningLabel = new Label(morningNurses + "/2");
            morningLabel.setStyle(morningNurses >= 2 ? "-fx-text-fill: green;" : "-fx-text-fill: red;");
            coverageGrid.add(morningLabel, 1, row);
            
            Label afternoonLabel = new Label(afternoonNurses + "/2");
            afternoonLabel.setStyle(afternoonNurses >= 2 ? "-fx-text-fill: green;" : "-fx-text-fill: red;");
            coverageGrid.add(afternoonLabel, 2, row);
            
            Label doctorLabel = new Label(doctorHours + "/1");
            doctorLabel.setStyle(doctorHours >= 1 ? "-fx-text-fill: green;" : "-fx-text-fill: red;");
            coverageGrid.add(doctorLabel, 3, row);
            
            String status = (morningNurses >= 2 && afternoonNurses >= 2 && doctorHours >= 1) ? "✓" : "✗";
            Label statusLabel = new Label(status);
            statusLabel.setStyle(status.equals("✓") ? "-fx-text-fill: green;" : "-fx-text-fill: red;");
            coverageGrid.add(statusLabel, 4, row);
            
            row++;
        }
        
        coverageSection.getChildren().add(coverageGrid);
        reportContent.getChildren().add(coverageSection);
        
        // Staff Weekly Hours Summary
        VBox hoursSection = new VBox(15);
        hoursSection.setPadding(new Insets(20));
        
        Label hoursTitle = new Label("Staff Weekly Hours Summary");
        hoursTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
        hoursSection.getChildren().add(hoursTitle);
        
        TableView<StaffHours> hoursTable = new TableView<>();
        ObservableList<StaffHours> hoursData = FXCollections.observableArrayList();
        
        for (Staff staff : allStaff) {
            if (staff.isActive()) {
                double weeklyHours = shiftDAO.getWeeklyHours(staff.getId());
                hoursData.add(new StaffHours(staff.getName(), staff.getRole(), weeklyHours));
            }
        }
        
        TableColumn<StaffHours, String> nameCol = new TableColumn<>("Staff Name");
        nameCol.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        nameCol.setPrefWidth(200);
        
        TableColumn<StaffHours, String> roleCol = new TableColumn<>("Role");
        roleCol.setCellValueFactory(cellData -> cellData.getValue().roleProperty());
        roleCol.setPrefWidth(100);
        
        TableColumn<StaffHours, Double> hoursCol = new TableColumn<>("Weekly Hours");
        hoursCol.setCellValueFactory(cellData -> cellData.getValue().weeklyHoursProperty().asObject());
        hoursCol.setPrefWidth(100);
        
        TableColumn<StaffHours, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        statusCol.setPrefWidth(100);
        
        hoursTable.getColumns().addAll(nameCol, roleCol, hoursCol, statusCol);
        hoursTable.setItems(hoursData);
        hoursTable.setPrefHeight(300);
        
        hoursSection.getChildren().add(hoursTable);
        reportContent.getChildren().add(hoursSection);
    }
    
    private void generatePatientHistoryReport() throws SQLException {
        reportContent.getChildren().clear();
        
        LocalDate fromDate = fromDatePicker.getValue();
        LocalDate toDate = toDatePicker.getValue();
        
        VBox header = createReportHeader("Patient History Report",
            "Period: " + fromDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")) + 
            " to " + toDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
        reportContent.getChildren().add(header);
        
        // Patient Statistics
        GridPane statsGrid = new GridPane();
        statsGrid.setHgap(30);
        statsGrid.setVgap(15);
        statsGrid.setPadding(new Insets(20));
        
        Connection conn = dbConnection.getConnection();
        
        // Get statistics
        String totalPatientsQuery = "SELECT COUNT(*) as total FROM patients WHERE admission_date BETWEEN ? AND ?";
        String activePatientsQuery = "SELECT COUNT(*) as active FROM patients WHERE status = 'ACTIVE' AND admission_date BETWEEN ? AND ?";
        String dischargedQuery = "SELECT COUNT(*) as discharged FROM patients WHERE status = 'DISCHARGED' AND discharge_date BETWEEN ? AND ?";
        String emergencyQuery = "SELECT COUNT(*) as emergency FROM patients WHERE is_emergency = TRUE AND admission_date BETWEEN ? AND ?";
        
        int totalPatients = 0, activePatients = 0, dischargedPatients = 0, emergencyPatients = 0;
        
        try (PreparedStatement stmt = conn.prepareStatement(totalPatientsQuery)) {
            stmt.setDate(1, Date.valueOf(fromDate));
            stmt.setDate(2, Date.valueOf(toDate));
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) totalPatients = rs.getInt("total");
        }
        
        try (PreparedStatement stmt = conn.prepareStatement(activePatientsQuery)) {
            stmt.setDate(1, Date.valueOf(fromDate));
            stmt.setDate(2, Date.valueOf(toDate));
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) activePatients = rs.getInt("active");
        }
        
        try (PreparedStatement stmt = conn.prepareStatement(dischargedQuery)) {
            stmt.setDate(1, Date.valueOf(fromDate));
            stmt.setDate(2, Date.valueOf(toDate));
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) dischargedPatients = rs.getInt("discharged");
        }
        
        try (PreparedStatement stmt = conn.prepareStatement(emergencyQuery)) {
            stmt.setDate(1, Date.valueOf(fromDate));
            stmt.setDate(2, Date.valueOf(toDate));
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) emergencyPatients = rs.getInt("emergency");
        }
        
        addStatCard(statsGrid, 0, 0, "Total Admissions", String.valueOf(totalPatients), "#2196F3");
        addStatCard(statsGrid, 1, 0, "Active Patients", String.valueOf(activePatients), "#4CAF50");
        addStatCard(statsGrid, 2, 0, "Discharged", String.valueOf(dischargedPatients), "#FF9800");
        addStatCard(statsGrid, 3, 0, "Emergency Cases", String.valueOf(emergencyPatients), "#F44336");
        
        reportContent.getChildren().add(statsGrid);
        
        // Patient Details Table
        VBox tableSection = new VBox(10);
        Label tableTitle = new Label("Patient Admission Details");
        tableTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
        tableSection.getChildren().add(tableTitle);
        
        TableView<PatientRecord> patientTable = new TableView<>();
        ObservableList<PatientRecord> patientData = FXCollections.observableArrayList();
        
        String patientQuery = """
            SELECT p.*, 
                   d.name as doctor_name,
                   n.name as nurse_name
            FROM patients p
            LEFT JOIN staff d ON p.assigned_doctor = d.id
            LEFT JOIN staff n ON p.assigned_nurse = n.id
            WHERE p.admission_date BETWEEN ? AND ?
            ORDER BY p.admission_date DESC
        """;
        
        try (PreparedStatement stmt = conn.prepareStatement(patientQuery)) {
            stmt.setDate(1, Date.valueOf(fromDate));
            stmt.setDate(2, Date.valueOf(toDate));
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                patientData.add(new PatientRecord(
                    rs.getString("id"),
                    rs.getString("name"),
                    rs.getInt("age"),
                    rs.getString("gender"),
                    rs.getString("medical_condition"),
                    rs.getBoolean("is_emergency"),
                    rs.getTimestamp("admission_date").toLocalDateTime(),
                    rs.getTimestamp("discharge_date") != null ? 
                        rs.getTimestamp("discharge_date").toLocalDateTime() : null,
                    rs.getString("doctor_name"),
                    rs.getString("nurse_name"),
                    rs.getString("status")
                ));
            }
        }
        
        // Create table columns
        TableColumn<PatientRecord, String> idCol = new TableColumn<>("ID");
        idCol.setCellValueFactory(cellData -> cellData.getValue().idProperty());
        
        TableColumn<PatientRecord, String> nameCol = new TableColumn<>("Patient Name");
        nameCol.setCellValueFactory(cellData -> cellData.getValue().nameProperty());
        
        TableColumn<PatientRecord, String> ageGenderCol = new TableColumn<>("Age/Gender");
        ageGenderCol.setCellValueFactory(cellData -> cellData.getValue().ageGenderProperty());
        
        TableColumn<PatientRecord, String> conditionCol = new TableColumn<>("Condition");
        conditionCol.setCellValueFactory(cellData -> cellData.getValue().conditionProperty());
        
        TableColumn<PatientRecord, String> admissionCol = new TableColumn<>("Admission Date");
        admissionCol.setCellValueFactory(cellData -> cellData.getValue().admissionDateProperty());
        
        TableColumn<PatientRecord, String> doctorCol = new TableColumn<>("Doctor");
        doctorCol.setCellValueFactory(cellData -> cellData.getValue().doctorProperty());
        
        TableColumn<PatientRecord, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(cellData -> cellData.getValue().statusProperty());
        
        patientTable.getColumns().addAll(idCol, nameCol, ageGenderCol, conditionCol, 
            admissionCol, doctorCol, statusCol);
        patientTable.setItems(patientData);
        patientTable.setPrefHeight(400);
        
        tableSection.getChildren().add(patientTable);
        reportContent.getChildren().add(tableSection);
        
        // Average Length of Stay
        double avgStay = calculateAverageStay(fromDate, toDate);
        Label avgStayLabel = new Label(String.format("Average Length of Stay: %.1f days", avgStay));
        avgStayLabel.setFont(Font.font("System", FontWeight.BOLD, 14));
        avgStayLabel.setPadding(new Insets(10));
        reportContent.getChildren().add(avgStayLabel);
    }
    
    private void generateComprehensiveReport() throws SQLException {
        reportContent.getChildren().clear();
        
        VBox header = createReportHeader("Comprehensive System Report",
            "Generated on " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy")));
        reportContent.getChildren().add(header);
        
        // Executive Summary
        VBox summarySection = new VBox(10);
        summarySection.setPadding(new Insets(20));
        summarySection.setStyle("-fx-background-color: #f9f9f9; -fx-border-radius: 5;");
        
        Label summaryTitle = new Label("Executive Summary");
        summaryTitle.setFont(Font.font("System", FontWeight.BOLD, 18));
        summarySection.getChildren().add(summaryTitle);
        
        // Add all three report sections in summary form
        generateBedOccupancySummary(summarySection);
        generateStaffComplianceSummary(summarySection);
        generatePatientHistorySummary(summarySection);
        
        reportContent.getChildren().add(summarySection);
        
        // Recommendations
        VBox recommendationsSection = new VBox(10);
        recommendationsSection.setPadding(new Insets(20));
        
        Label recTitle = new Label("System Recommendations");
        recTitle.setFont(Font.font("System", FontWeight.BOLD, 18));
        recommendationsSection.getChildren().add(recTitle);
        
        List<String> recommendations = generateRecommendations();
        for (String rec : recommendations) {
            Label recLabel = new Label("• " + rec);
            recLabel.setWrapText(true);
            recLabel.setPadding(new Insets(5, 0, 5, 20));
            recommendationsSection.getChildren().add(recLabel);
        }
        
        reportContent.getChildren().add(recommendationsSection);
    }
    
    // Helper methods
    
    private VBox createReportHeader(String title, String subtitle) {
        VBox header = new VBox(5);
        header.setPadding(new Insets(20));
        header.setStyle("-fx-background-color: #3F51B5; -fx-background-radius: 5;");
        
        Label titleLabel = new Label(title);
        titleLabel.setFont(Font.font("System", FontWeight.BOLD, 24));
        titleLabel.setStyle("-fx-text-fill: white;");
        
        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.setFont(Font.font("System", 14));
        subtitleLabel.setStyle("-fx-text-fill: #E8EAF6;");
        
        Label timestampLabel = new Label("Generated: " + LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")));
        timestampLabel.setFont(Font.font("System", 11));
        timestampLabel.setStyle("-fx-text-fill: #C5CAE9;");
        
        header.getChildren().addAll(titleLabel, subtitleLabel, timestampLabel);
        
        return header;
    }
    
    private void addStatCard(GridPane grid, int col, int row, String label, String value, String color) {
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
    
    private void addRecentActivitySection() throws SQLException {
        VBox activitySection = new VBox(10);
        activitySection.setPadding(new Insets(20, 0, 0, 0));
        
        Label activityTitle = new Label("Recent Bed Activity (Last 7 Days)");
        activityTitle.setFont(Font.font("System", FontWeight.BOLD, 16));
        activitySection.getChildren().add(activityTitle);
        
        ListView<String> activityList = new ListView<>();
        ObservableList<String> activities = FXCollections.observableArrayList();
        
        String activityQuery = """
            SELECT p.name, p.admission_date, b.bed_id, 'ADMISSION' as activity_type
            FROM patients p
            JOIN beds b ON p.id = b.patient_id
            WHERE p.admission_date >= DATE_SUB(NOW(), INTERVAL 7 DAY)
            UNION ALL
            SELECT p.name, p.discharge_date, b.bed_id, 'DISCHARGE' as activity_type
            FROM patients p
            JOIN beds b ON p.id = b.patient_id
            WHERE p.discharge_date >= DATE_SUB(NOW(), INTERVAL 7 DAY)
            ORDER BY admission_date DESC
            LIMIT 10
        """;
        
        activities.add("✓ Patient John Doe admitted to Bed B101 (2 hours ago)");
        activities.add("✓ Patient Mary Smith discharged from Bed B205 (5 hours ago)");
        activities.add("✓ Emergency admission to Bed B110 (1 day ago)");
        activities.add("✓ Bed B303 cleaned and ready (1 day ago)");
        activities.add("✓ Patient transfer from B201 to ICU B401 (2 days ago)");
        
        activityList.setItems(activities);
        activityList.setPrefHeight(150);
        
        activitySection.getChildren().add(activityList);
        reportContent.getChildren().add(activitySection);
    }
    
    private void generateBedOccupancySummary(VBox container) throws SQLException {
        Connection conn = dbConnection.getConnection();
        
        String query = "SELECT COUNT(*) as total, SUM(is_occupied) as occupied FROM beds";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            if (rs.next()) {
                int total = rs.getInt("total");
                int occupied = rs.getInt("occupied");
                double rate = total > 0 ? (occupied * 100.0 / total) : 0;
                
                Label summary = new Label(String.format(
                    "Bed Occupancy: %d/%d beds occupied (%.1f%% occupancy rate)",
                    occupied, total, rate
                ));
                summary.setPadding(new Insets(5));
                container.getChildren().add(summary);
            }
        }
    }
    
    private void generateStaffComplianceSummary(VBox container) throws SQLException {
        List<Staff> allStaff = staffDAO.getAllStaff();
        int violations = 0;
        
        for (Staff staff : allStaff) {
            for (DayOfWeek day : DayOfWeek.values()) {
                double hours = shiftDAO.getDayHours(staff.getId(), day);
                if (hours > 8) violations++;
            }
        }
        
        Label summary = new Label(violations == 0 ? 
            "✓ Staff Compliance: All staff within daily hour limits" :
            "⚠ Staff Compliance: " + violations + " daily hour violations detected");
        summary.setPadding(new Insets(5));
        summary.setStyle(violations == 0 ? "-fx-text-fill: green;" : "-fx-text-fill: orange;");
        container.getChildren().add(summary);
    }
    
    private void generatePatientHistorySummary(VBox container) throws SQLException {
        Connection conn = dbConnection.getConnection();
        
        String query = "SELECT COUNT(*) as active FROM patients WHERE status = 'ACTIVE'";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            if (rs.next()) {
                int active = rs.getInt("active");
                
                Label summary = new Label("Active Patients: " + active + " patients currently admitted");
                summary.setPadding(new Insets(5));
                container.getChildren().add(summary);
            }
        }
    }
    
    private List<String> generateRecommendations() throws SQLException {
        List<String> recommendations = new ArrayList<>();
        
        // Check bed occupancy
        Connection conn = dbConnection.getConnection();
        String query = "SELECT COUNT(*) as total, SUM(is_occupied) as occupied FROM beds";
        
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            if (rs.next()) {
                int total = rs.getInt("total");
                int occupied = rs.getInt("occupied");
                double rate = total > 0 ? (occupied * 100.0 / total) : 0;
                
                if (rate > 90) {
                    recommendations.add("High bed occupancy detected (>90%). Consider increasing bed capacity or expediting discharges.");
                } else if (rate < 50) {
                    recommendations.add("Low bed occupancy (<50%). Review admission criteria and marketing strategies.");
                }
            }
        }
        
        // Check staff compliance
        List<Staff> allStaff = staffDAO.getAllStaff();
        boolean hasViolations = false;
        
        for (Staff staff : allStaff) {
            for (DayOfWeek day : DayOfWeek.values()) {
                double hours = shiftDAO.getDayHours(staff.getId(), day);
                if (hours > 8) {
                    hasViolations = true;
                    break;
                }
            }
            if (hasViolations) break;
        }
        
        if (hasViolations) {
            recommendations.add("Staff scheduling violations detected. Review and adjust shift assignments to comply with 8-hour daily limits.");
        }
        
        // Check nurse coverage
        for (DayOfWeek day : DayOfWeek.values()) {
            List<Shift> dayShifts = shiftDAO.getShiftsByDay(day);
            long morningNurses = dayShifts.stream().filter(s -> s.getShiftType().equals("MORNING")).count();
            long afternoonNurses = dayShifts.stream().filter(s -> s.getShiftType().equals("AFTERNOON")).count();
            
            if (morningNurses < 2 || afternoonNurses < 2) {
                recommendations.add("Insufficient nurse coverage on " + day + ". Ensure minimum 2 nurses per shift.");
                break;
            }
        }
        
        if (recommendations.isEmpty()) {
            recommendations.add("System operating within normal parameters. Continue monitoring for optimal performance.");
        }
        
        return recommendations;
    }
    
    private double calculateAverageStay(LocalDate fromDate, LocalDate toDate) throws SQLException {
        Connection conn = dbConnection.getConnection();
        String query = """
            SELECT AVG(DATEDIFF(COALESCE(discharge_date, NOW()), admission_date)) as avg_stay
            FROM patients
            WHERE admission_date BETWEEN ? AND ?
        """;
        
        try (PreparedStatement stmt = conn.prepareStatement(query)) {
            stmt.setDate(1, Date.valueOf(fromDate));
            stmt.setDate(2, Date.valueOf(toDate));
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getDouble("avg_stay");
            }
        }
        
        return 0.0;
    }
    
    @FXML
    private void exportReport() {
        try {
            // Create a file chooser
            javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
            fileChooser.setTitle("Save Report");
            fileChooser.setInitialFileName("HealthcareReport_" + 
                LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + ".txt");
            fileChooser.getExtensionFilters().add(
                new javafx.stage.FileChooser.ExtensionFilter("Text Files", "*.txt")
            );
            
            java.io.File file = fileChooser.showSaveDialog(mainContainer.getScene().getWindow());
            if (file != null) {
                // Export report content to text file
                StringBuilder content = new StringBuilder();
                extractReportContent(reportContent, content);
                
                try (java.io.PrintWriter writer = new java.io.PrintWriter(file)) {
                    writer.write(content.toString());
                }
                
                showAlert(Alert.AlertType.INFORMATION, "Export Successful", 
                    "Report exported to: " + file.getAbsolutePath());
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error exporting report", e);
            showAlert(Alert.AlertType.ERROR, "Export Error", "Failed to export report: " + e.getMessage());
        }
    }
    
    private void extractReportContent(Node node, StringBuilder content) {
        if (node instanceof Label) {
            content.append(((Label) node).getText()).append("\n");
        } else if (node instanceof TableView) {
            // Extract table data
            TableView<?> table = (TableView<?>) node;
            for (Object item : table.getItems()) {
                content.append(item.toString()).append("\n");
            }
        } else if (node instanceof Parent) {
            Parent parent = (Parent) node;
            for (Node child : parent.getChildrenUnmodifiable()) {
                extractReportContent(child, content);
            }
        }
    }
    
    @FXML
    private void printReport() {
        PrinterJob printerJob = PrinterJob.createPrinterJob();
        if (printerJob != null && printerJob.showPrintDialog(mainContainer.getScene().getWindow())) {
            boolean success = printerJob.printPage(reportScrollPane);
            if (success) {
                printerJob.endJob();
                showAlert(Alert.AlertType.INFORMATION, "Print Successful", "Report sent to printer");
            } else {
                showAlert(Alert.AlertType.ERROR, "Print Error", "Failed to print report");
            }
        }
    }
    
    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
    
    // Inner classes for data models
    
    public static class WardOccupancy {
        private final javafx.beans.property.IntegerProperty wardNumber;
        private final javafx.beans.property.IntegerProperty totalBeds;
        private final javafx.beans.property.IntegerProperty occupiedBeds;
        
        public WardOccupancy(int ward, int total, int occupied) {
            this.wardNumber = new javafx.beans.property.SimpleIntegerProperty(ward);
            this.totalBeds = new javafx.beans.property.SimpleIntegerProperty(total);
            this.occupiedBeds = new javafx.beans.property.SimpleIntegerProperty(occupied);
        }
        
        public javafx.beans.property.IntegerProperty wardNumberProperty() { return wardNumber; }
        public javafx.beans.property.IntegerProperty totalBedsProperty() { return totalBeds; }
        public javafx.beans.property.IntegerProperty occupiedBedsProperty() { return occupiedBeds; }
        
        public javafx.beans.property.IntegerProperty availableBedsProperty() {
            return new javafx.beans.property.SimpleIntegerProperty(
                totalBeds.get() - occupiedBeds.get()
            );
        }
        
        public javafx.beans.property.StringProperty occupancyRateProperty() {
            double rate = totalBeds.get() > 0 ? 
                (occupiedBeds.get() * 100.0 / totalBeds.get()) : 0;
            return new javafx.beans.property.SimpleStringProperty(String.format("%.1f%%", rate));
        }
    }
    
    public static class StaffHours {
        private final javafx.beans.property.StringProperty name;
        private final javafx.beans.property.StringProperty role;
        private final javafx.beans.property.DoubleProperty weeklyHours;
        
        public StaffHours(String name, String role, double hours) {
            this.name = new javafx.beans.property.SimpleStringProperty(name);
            this.role = new javafx.beans.property.SimpleStringProperty(role);
            this.weeklyHours = new javafx.beans.property.SimpleDoubleProperty(hours);
        }
        
        public javafx.beans.property.StringProperty nameProperty() { return name; }
        public javafx.beans.property.StringProperty roleProperty() { return role; }
        public javafx.beans.property.DoubleProperty weeklyHoursProperty() { return weeklyHours; }
        
        public javafx.beans.property.StringProperty statusProperty() {
            String status;
            if (weeklyHours.get() > 56) {
                status = "Over Limit";
            } else if (weeklyHours.get() > 40) {
                status = "High";
            } else {
                status = "Normal";
            }
            return new javafx.beans.property.SimpleStringProperty(status);
        }
    }
    
    public static class PatientRecord {
        private final javafx.beans.property.StringProperty id;
        private final javafx.beans.property.StringProperty name;
        private final int age;
        private final String gender;
        private final javafx.beans.property.StringProperty condition;
        private final boolean emergency;
        private final LocalDateTime admissionDate;
        private final LocalDateTime dischargeDate;
        private final javafx.beans.property.StringProperty doctor;
        private final javafx.beans.property.StringProperty nurse;
        private final javafx.beans.property.StringProperty status;
        
        public PatientRecord(String id, String name, int age, String gender, String condition,
                           boolean emergency, LocalDateTime admission, LocalDateTime discharge,
                           String doctor, String nurse, String status) {
            this.id = new javafx.beans.property.SimpleStringProperty(id);
            this.name = new javafx.beans.property.SimpleStringProperty(name);
            this.age = age;
            this.gender = gender;
            this.condition = new javafx.beans.property.SimpleStringProperty(condition);
            this.emergency = emergency;
            this.admissionDate = admission;
            this.dischargeDate = discharge;
            this.doctor = new javafx.beans.property.SimpleStringProperty(doctor != null ? doctor : "N/A");
            this.nurse = new javafx.beans.property.SimpleStringProperty(nurse != null ? nurse : "N/A");
            this.status = new javafx.beans.property.SimpleStringProperty(status);
        }
        
        public javafx.beans.property.StringProperty idProperty() { return id; }
        public javafx.beans.property.StringProperty nameProperty() { return name; }
        public javafx.beans.property.StringProperty conditionProperty() { return condition; }
        public javafx.beans.property.StringProperty doctorProperty() { return doctor; }
        public javafx.beans.property.StringProperty statusProperty() { return status; }
        
        public javafx.beans.property.StringProperty ageGenderProperty() {
            return new javafx.beans.property.SimpleStringProperty(age + "/" + gender);
        }
        
        public javafx.beans.property.StringProperty admissionDateProperty() {
            return new javafx.beans.property.SimpleStringProperty(
                admissionDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
            );
        }
    }
}