package com.healthcare;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;
import org.junit.platform.suite.api.SuiteDisplayName;

/**
 * Main test suite runner for Healthcare Management System
 * This runs all test classes in the appropriate order
 */
@Suite
@SuiteDisplayName("Healthcare Management System - Complete Test Suite")
@SelectClasses({
    MainAppTest.class,
    BedManagementTest.class,
    MedicationManagementTest.class,
    ModelTest.class,
    ValidationTest.class,
    TimeBasedFunctionalityTest.class,
    DatabaseConnectionTest.class,
    SessionManagerTest.class
})
public class HealthcareTestSuite {
    // This class remains empty, it is used only as a test suite holder
}