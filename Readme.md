# RMIT Healthcare Management System

## 📋 Project Overview

The RMIT Healthcare Management System is a comprehensive JavaFX application designed to manage high-care patients in the RMIT Care Home facility. This system provides role-based access for staff to manage patients, beds, prescriptions, medications, and generate compliance reports with real-time data visualization.


## 🎯 Key Features

### Core Functionality
- ✅ **Patient Management**: Admit, view, update, and discharge patients
- 🛏️ **Bed Management**: Visual real-time bed occupancy tracking across 2 wards (32 beds total)
- 💊 **Prescription System**: Doctor-only prescription creation during designated hours (10-11 AM)
- 💉 **Medication Administration**: Nurse medication tracking with shift-based restrictions
- 👥 **Staff Management**: Add/modify staff with shift assignments and compliance checking
- 📊 **Reports & Analytics**: Real-time reports on bed occupancy, staff compliance, and patient history
- 🔐 **Role-Based Access Control**: Different interfaces for Admin, Doctor, Nurse, and Receptionist

### Technical Highlights
- JavaFX GUI with programmatic and FXML-based interfaces
- SQLite database with JDBC for persistent storage
- Java Serialization for session state management
- Singleton pattern for core services (CareHome, SessionManager, DatabaseConnection)
- DAO pattern for database operations
- Real-time updates with JavaFX Timeline
- Comprehensive exception handling
- JUnit test coverage for business rules

---

## 🏗️ System Architecture

### Ward & Bed Structure
```
2 Wards (Ward 1 & Ward 2)
└── 6 Rooms each (R1-R6, R7-R12)
    ├── Rooms 1-5: 3 beds each (Standard rooms - gender-segregated)
    └── Room 6, 12: 1 bed each (Isolation rooms - any gender)

Total: 32 beds (30 standard + 2 isolation)
Bed ID Format: R{room}-B{bed} (e.g., R1-B1, R6-B1)
```

### Technology Stack
- **Language**: Java 11+
- **GUI Framework**: JavaFX 11+
- **Database**: SQLite (JDBC)
- **Build Tool**: Maven
- **Testing**: JUnit 4/5
- **Version Control**: Git/GitHub
- **IDE**: IntelliJ IDEA / Eclipse

---

## 📂 Project Structure

```
src/
├── main/
│   ├── java/com/rmit/healthcare/
│   │   ├── MainApp.java                          # Application entry point
│   │   ├── controller/                           # JavaFX Controllers
│   │   │   ├── PatientController.java
│   │   │   ├── PrescriptionController.java
│   │   │   ├── StaffController.java
│   │   │   └── ReportsController.java
│   │   ├── model/                                # Domain Models
│   │   │   ├── User.java
│   │   │   ├── Staff.java (abstract)
│   │   │   ├── Doctor.java
│   │   │   ├── Nurse.java
│   │   │   ├── Manager.java
│   │   │   ├── Patient.java
│   │   │   ├── Prescription.java
│   │   │   ├── Medicine.java
│   │   │   ├── Ward.java
│   │   │   ├── Room.java
│   │   │   └── Bed.java
│   │   ├── dao/                                  # Data Access Objects
│   │   │   ├── DatabaseConnection.java (Singleton)
│   │   │   ├── PatientDAO.java
│   │   │   ├── PrescriptionDAO.java
│   │   │   └── StaffDAO.java
│   │   ├── service/                              # Business Logic
│   │   │   ├── CareHome.java (Singleton)
│   │   │   └── DataPersistenceService.java (Singleton)
│   │   └── util/                                 # Utilities
│   │       ├── SessionManager.java (Singleton)
│   │       └── ReportDataFetcher.java
│   └── resources/
│       ├── fxml/                                 # FXML Layouts
│       │   ├── login.fxml
│       │   ├── Patient.fxml
│       │   ├── Prescription.fxml
│       │   ├── Staff.fxml
│       │   └── Reports.fxml
│       ├── css/
│       │   └── style.css
│       ├── images/
│       │   └── icon.png
│       └── application.properties
└── test/java/com/rmit/healthcare/
    ├── CareHomeTest.java
    ├── PatientTest.java
    ├── ShiftComplianceTest.java
    └── BedAssignmentTest.java
```

---

## 🚀 Installation & Setup

### Prerequisites
- **JDK 11 or higher** - [Download](https://www.oracle.com/java/technologies/javase-jdk11-downloads.html)
- **Maven 3.6+** - [Download](https://maven.apache.org/download.cgi)
- **JavaFX SDK 11+** - [Download](https://gluonhq.com/products/javafx/)
- **Git** - [Download](https://git-scm.com/downloads)

### Clone Repository
```bash
git clone https://github.com/yourusername/rmit-healthcare-system.git
cd rmit-healthcare-system
```

### Build Project
```bash
mvn clean compile
```

### Run Application
```bash
mvn javafx:run
```

### Run Tests
```bash
mvn test
```

### Package as JAR
```bash
mvn package
java -jar target/healthcare-management-1.0.0.jar
```

---

## 🔑 Login Credentials

### Test Users (Hardcoded for Development)

| Username      | Password      | Role          | Access Level |
|--------------|---------------|---------------|--------------|
| admin        | admin123      | ADMIN         | Full access to all features |
| doctor       | doctor123     | DOCTOR        | Patients (read), Prescriptions, Bed Status |
| nurse        | nurse123      | NURSE         | Patients (read), Medications, Bed Management |
---

## 📖 User Guide

### 1. Login
1. Launch application
2. Enter username and password
3. Click "Login" or press Enter

### 2. Admin Functions

#### Patient Management
- **Admit Patient**: Click "➕ Admit New Patient" → Fill form → Select bed → Save
- **View Details**: Click patient row → See details panel
- **Discharge**: Select patient → Click "Discharge" → Confirm

#### Staff Management
- **Add Staff**: Click "Add Staff" → Fill form → Assign shifts (for nurses) → Save
- **Modify Staff**: Select staff → Click "Edit" → Update details → Save
- **Shift Assignment**: 
  - Morning: 8 AM - 4 PM (8 hours)
  - Afternoon: 2 PM - 10 PM (8 hours)
  - Max 8 hours per day per nurse
  - Must have 2 nurses per shift per day

#### Reports
- Select report type from dropdown
- Choose date range (if applicable)
- Click "Generate Report"
- Use "Export" to save as .txt file
- Use "Print" to print report

### 3. Doctor Functions

#### View Patients (Read-Only)
- Browse patient list
- Click patient to view details
- Cannot add/edit/discharge

#### Create Prescriptions
- **⚠️ TIME RESTRICTION: 10:00 AM - 11:00 AM ONLY**
- Navigate to "Prescriptions" tab
- Click in prescription form area
- Select patient from dropdown
- Enter diagnosis
- Add medicines:
  - Medicine name, dosage, frequency, route, times
  - Click "Add" to add to list
  - Can add multiple medicines
- Enter optional notes
- Click "Save Prescription" (only enabled during Doctor Hour)

#### View Bed Status
- Real-time visual representation
- Color coding:
  - 🟢 Green: Available
  - 🔵 Blue: Occupied by Male
  - 🔴 Pink: Occupied by Female
  - 🟡 Yellow border: Isolation room
- Hover over bed for patient details
- Auto-refreshes every 5 seconds

### 4. Nurse Functions

#### View Patients (Read-Only)
- Same as Doctor view

#### Administer Medications
- **⚠️ SHIFT RESTRICTION: Must be on shift**
  - Morning Shift: 8:00 AM - 4:00 PM
  - Afternoon Shift: 2:00 PM - 10:00 PM
- Navigate to "Medications" tab
- Current shift status shown at top:
  - ✅ Green = ON SHIFT (buttons enabled)
  - ❌ Red = OFF SHIFT (buttons disabled)
- Pending medications shown in table
- Select medication row
- **To Administer**:
  - Click "✓ Administer"
  - Enter optional notes
  - Confirm
  - Logged to administration history
- **To Skip**:
  - Click "⊗ Skip (With Reason)"
  - Enter REQUIRED reason
  - Confirm
  - Logged with reason

#### Transfer Patients Between Beds
- Navigate to "Bed Management" tab
- **Left Panel**: Select patient to move
- **Right Panel**: Select destination bed
- System validates:
  - Bed is available (not occupied)
  - Not same bed as current
  - Gender compatibility (for standard rooms)
- Validation status shown in orange box
- Click "Transfer Patient" when validation passes
- Confirm action
- Database updates atomically

---

## 🔒 Business Rules & Compliance

### Patient Admission Rules
1. **Standard Rooms (3 beds)**: All patients must be same gender
2. **Isolation Rooms (1 bed)**: Any gender allowed
3. Bed must be vacant before assignment
4. Patient assigned unique ID: `PAT` + timestamp

### Staff Shift Compliance
1. **Nurse Shifts**:
   - Morning: 8:00 AM - 4:00 PM
   - Afternoon: 2:00 PM - 10:00 PM
   - 2 nurses required per shift per day
   - Maximum 8 hours per nurse per day
2. **Doctor Hours**:
   - 1 doctor hour per day: 10:00 AM - 11:00 AM
3. `CareHome.checkCompliance()` throws `ComplianceException` if violated

### Prescription Rules
1. Only doctors can create prescriptions
2. Only during Doctor Hour (10:00 AM - 11:00 AM)
3. Must select active patient
4. Must include at least one medicine
5. Each prescription gets unique ID: `PRESC-` + timestamp

### Medication Administration Rules
1. Only nurses can administer/skip medications
2. Only during assigned shifts
3. Must provide reason if skipping medication
4. All actions logged with timestamp + staff ID
5. Audit trail preserved in database

### Patient Transfer Rules
1. Only nurses can transfer patients
2. Destination bed must be available
3. Cannot transfer to same bed
4. Gender validation for standard rooms
5. Database transaction ensures atomicity

---

## 🗄️ Database Schema

### Tables

#### `patients`
```sql
CREATE TABLE patients (
    patient_id VARCHAR(50) PRIMARY KEY,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    age INTEGER,
    gender VARCHAR(10),
    medical_condition TEXT,
    current_bed_id VARCHAR(20),
    admission_date TIMESTAMP,
    discharge_date TIMESTAMP,
    is_emergency BOOLEAN,
    status VARCHAR(20)
);
```

#### `beds`
```sql
CREATE TABLE beds (
    bed_id VARCHAR(20) PRIMARY KEY,
    ward_number INTEGER,
    room_number INTEGER,
    bed_number INTEGER,
    is_occupied BOOLEAN,
    room_type VARCHAR(20)
);
```

#### `prescriptions`
```sql
CREATE TABLE prescriptions (
    prescription_id VARCHAR(50) PRIMARY KEY,
    patient_id VARCHAR(50),
    doctor_id VARCHAR(50),
    diagnosis TEXT,
    prescription_date TIMESTAMP,
    is_active BOOLEAN,
    notes TEXT,
    FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    FOREIGN KEY (doctor_id) REFERENCES staff(staff_id)
);
```

#### `medicines`
```sql
CREATE TABLE medicines (
    medicine_id VARCHAR(50) PRIMARY KEY,
    prescription_id VARCHAR(50),
    name VARCHAR(200),
    dosage VARCHAR(100),
    frequency VARCHAR(100),
    route VARCHAR(50),
    administration_time VARCHAR(200),
    instructions TEXT,
    FOREIGN KEY (prescription_id) REFERENCES prescriptions(prescription_id)
);
```

#### `medication_records`
```sql
CREATE TABLE medication_records (
    record_id VARCHAR(50) PRIMARY KEY,
    patient_id VARCHAR(50),
    nurse_id VARCHAR(50),
    prescription_id VARCHAR(50),
    medicine_id VARCHAR(50),
    scheduled_time TIMESTAMP,
    administered_time TIMESTAMP,
    was_administered BOOLEAN,
    reason_not_given TEXT,
    notes TEXT,
    FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
    FOREIGN KEY (nurse_id) REFERENCES staff(staff_id)
);
```

#### `staff`
```sql
CREATE TABLE staff (
    staff_id VARCHAR(50) PRIMARY KEY,
    name VARCHAR(200),
    age INTEGER,
    gender VARCHAR(10),
    role VARCHAR(50),
    username VARCHAR(100) UNIQUE,
    password VARCHAR(200),
    department VARCHAR(100),
    specialization VARCHAR(100),
    license_number VARCHAR(100)
);
```

---

## 🧪 Testing

### JUnit Test Cases

The project includes comprehensive test coverage for business rules:

#### 1. Patient Admission Tests
```java
@Test
public void testAdmitPatientToVacantBed() {
    // Should succeed
}

@Test(expected = BedOccupancyException.class)
public void testAdmitPatientToOccupiedBed() {
    // Should throw exception
}

@Test(expected = GenderException.class)
public void testAdmitDifferentGenderToStandardRoom() {
    // Should throw exception for standard rooms
}
```

#### 2. Shift Compliance Tests
```java
@Test(expected = ComplianceException.class)
public void testNurseExceedsHourLimit() {
    // Should throw when nurse assigned >8 hours/day
}

@Test
public void testValidShiftAssignment() {
    // Should succeed with valid shift pattern
}
```

#### 3. Prescription Tests
```java
@Test(expected = UnauthorizedException.class)
public void testNurseCannnotCreatePrescription() {
    // Should throw when non-doctor tries to prescribe
}

@Test(expected = TimeRestrictionException.class)
public void testPrescriptionOutsideDoctorHour() {
    // Should throw when outside 10-11 AM
}
```

#### 4. Bed Transfer Tests
```java
@Test
public void testSuccessfulBedTransfer() {
    // Should succeed with valid transfer
}

@Test(expected = BedOccupancyException.class)
public void testTransferToOccupiedBed() {
    // Should throw exception
}
```

### Running Tests
```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=CareHomeTest

# Run with coverage report
mvn clean test jacoco:report
```

---

## 🔄 Application Flow

### 1. Startup Sequence
```
MainApp.main()
  → init()
    → Load application.properties
    → Initialize DatabaseConnection (Singleton)
    → Test database connection
    → Initialize CareHome (Singleton)
    → Initialize DataPersistenceService (Singleton)
  → start(Stage)
    → Configure primary stage
    → showLoginScreen()
```

### 2. Authentication Flow
```
User enters credentials
  → Authenticate against hardcoded users (or database)
  → Create User object with role
  → SessionManager.startSession(user)
  → Create corresponding Staff object (Doctor/Nurse/Manager)
  → showDashboard()
```

### 3. Dashboard Rendering
```
showDashboard()
  → Create BorderPane layout
  → Top: Welcome bar + logout button
  → Center: TabPane with role-specific tabs
    - ADMIN: Patients, Staff, Reports
    - DOCTOR: Patients(RO), Prescriptions, Bed Status
    - NURSE: Patients(RO), Medications, Bed Management
```

### 4. Patient Admission Flow
```
Click "Admit Patient"
  → Open admission dialog
  → Collect patient data
  → Validate gender vs. room type
  → Check bed availability
  → Generate patient_id = "PAT" + timestamp
  → BEGIN TRANSACTION
    → INSERT INTO patients
    → UPDATE beds SET is_occupied = true
  → COMMIT
  → Refresh patient table
```

### 5. Prescription Creation Flow
```
Check current time is between 10:00-11:00
  → If YES: Enable form
  → If NO: Disable form, show warning

Doctor fills form:
  → Select patient
  → Enter diagnosis
  → Add medicines (can add multiple)
  → Enter notes

Click "Save Prescription"
  → Double-check time restriction
  → Validate all required fields
  → Generate prescription_id = "PRESC-" + timestamp
  → Generate medicine_id for each medicine
  → BEGIN TRANSACTION
    → INSERT INTO prescriptions
    → INSERT INTO medicines (for each)
  → COMMIT
  → Add to prescription table
  → Clear form
```

### 6. Medication Administration Flow
```
Load pending medications:
  → Query active prescriptions JOIN medicines
  → Parse administration_time CSV
  → Create MedicationTask for each time slot
  → Display in table

Check nurse shift status every second:
  → If ON SHIFT: Enable buttons, green banner
  → If OFF SHIFT: Disable buttons, red banner

Nurse selects medication and clicks "Administer":
  → Double-check shift status
  → Open dialog for notes
  → Generate record_id = "MR-" + timestamp
  → INSERT INTO medication_records
    (was_administered = true, administered_time = NOW)
  → Log to administration history
  → Remove from pending table

Nurse selects medication and clicks "Skip":
  → Double-check shift status
  → Open dialog for REQUIRED reason
  → Validate reason not empty
  → INSERT INTO medication_records
    (was_administered = false, reason_not_given = user_input)
  → Log with reason
  → Remove from pending table
```

### 7. Bed Transfer Flow
```
Nurse selects patient (LEFT panel)
Nurse selects destination bed (RIGHT panel)

Validate transfer:
  → Bed is available (not occupied)
  → Not same as current bed
  → Gender compatible (for standard rooms)
  → Display validation status

Click "Transfer Patient" (enabled only if validation passes):
  → Confirm action
  → BEGIN TRANSACTION
    → UPDATE beds SET is_occupied = false 
      WHERE bed_id = old_bed
    → UPDATE beds SET is_occupied = true 
      WHERE bed_id = new_bed
    → UPDATE patients SET current_bed_id = new_bed 
      WHERE patient_id = ?
  → COMMIT
  → Refresh both tables
  → Show success message
```

### 8. Report Generation Flow
```
Select report type from dropdown
  → If historical report: Enable date pickers
  → If real-time report: Disable date pickers

Click "Generate Report"
  → Clear report content area
  → Based on type:
    
    BED OCCUPANCY:
      → ReportDataFetcher.getBedOccupancyData()
      → Query beds LEFT JOIN patients
      → Calculate statistics
      → Create visual report:
        - Summary cards
        - PieChart
        - Ward breakdown table
    
    STAFF COMPLIANCE:
      → ReportDataFetcher.getStaffComplianceData()
      → Check shift assignments
      → Validate 8-hour daily limit
      → Check coverage (2 nurses × 2 shifts × 7 days)
      → Display violations or ✓ compliant
      → Weekly shift coverage grid
    
    PATIENT HISTORY:
      → ReportDataFetcher.getPatientHistoryData(from, to)
      → Query patients in date range
      → Calculate average stay
      → Count emergency cases
      → List recent admissions
    
    COMPREHENSIVE:
      → Combine all report types
      → Executive summary
      → System recommendations

  → Enable "Export" and "Print" buttons

Click "Export":
  → Open FileChooser
  → Extract text from report nodes
  → Write to .txt file

Click "Print":
  → Create PrinterJob
  → Show print dialog
  → Print report content
```

### 9. Logout & Cleanup Flow
```
Click "Logout"
  → SessionManager.endSession()
  → Clear current user
  → showLoginScreen()

Click window close button:
  → handleExit()
  → Show confirmation dialog
  → If confirmed:
    → cleanup()
      → SessionManager.endSession()
      → DataPersistenceService.saveSystemState()
        (Serialize wards, patients, staff to .ser file)
      → DatabaseConnection.closeConnection()
    → Platform.exit()
    → System.exit(0)
```

---

## 🎨 Design Patterns Used

### 1. Singleton Pattern
**Classes**: `CareHome`, `SessionManager`, `DatabaseConnection`, `DataPersistenceService`

```java
public class CareHome {
    private static CareHome instance;
    
    private CareHome() { /* Private constructor */ }
    
    public static CareHome getInstance() {
        if (instance == null) {
            instance = new CareHome();
        }
        return instance;
    }
}
```

**Purpose**: Ensure only one instance of core services exists

### 2. DAO Pattern
**Classes**: `PatientDAO`, `PrescriptionDAO`, `StaffDAO`

```java
public class PatientDAO {
    public boolean addPatient(Patient patient) throws SQLException {
        // Database insert logic
    }
    
    public Patient getById(String patientId) throws SQLException {
        // Database query logic
    }
    
    public List<Patient> getAllActivePatients() throws SQLException {
        // Database query logic
    }
}
```

**Purpose**: Separate data access logic from business logic

### 3. Factory Pattern
**Used in**: User/Staff object creation based on role

```java
private static User createUserFromUsername(String username) {
    switch (username) {
        case "admin":
            return new User("1", "Administrator", "admin", 
                          "admin123", "ADMIN");
        case "doctor":
            return new User("2", "Dr. Smith", "doctor", 
                          "doctor123", "DOCTOR");
        // ... other cases
    }
}
```

**Purpose**: Create appropriate objects based on runtime conditions

### 4. Observer Pattern
**Used in**: JavaFX properties and listeners

```java
patientTable.getSelectionModel().selectedItemProperty()
    .addListener((obs, oldVal, newVal) -> {
        if (newVal != null) {
            displayPatientDetails(newVal);
        }
    });
```

**Purpose**: React to UI state changes

### 5. MVC Pattern
**Structure**: 
- **Model**: Entity classes (Patient, Prescription, etc.)
- **View**: FXML files + programmatic UI
- **Controller**: JavaFX controller classes

**Purpose**: Separate concerns for maintainability

---

## 🔐 Security Considerations

### Current Implementation
✅ Login required for all features  
✅ Role-based access control (different tabs per role)  
✅ Action validation before execution  
✅ Time-based restrictions (Doctor hour, Nurse shifts)  
✅ Audit trail (all medication records logged with staff ID)  

## 📚 Dependencies

### Maven Dependencies (pom.xml)
```xml
<dependencies>
    <!-- JavaFX -->
    <dependency>
        <groupId>org.openjfx</groupId>
        <artifactId>javafx-controls</artifactId>
        <version>11.0.2</version>
    </dependency>
    <dependency>
        <groupId>org.openjfx</groupId>
        <artifactId>javafx-fxml</artifactId>
        <version>11.0.2</version>
    </dependency>
    
    <!-- SQLite JDBC -->
    <dependency>
        <groupId>org.xerial</groupId>
        <artifactId>sqlite-jdbc</artifactId>
        <version>3.36.0.3</version>
    </dependency>
    
    <!-- JUnit -->
    <dependency>
        <groupId>junit</groupId>
        <artifactId>junit</artifactId>
        <version>4.13.2</version>
        <scope>test</scope>
    </dependency>
    
    <!-- Logging -->
    <dependency>
        <groupId>org.slf4j</groupId>
        <artifactId>slf4j-simple</artifactId>
        <version>1.7.32</version>
    </dependency>
</dependencies>
```

