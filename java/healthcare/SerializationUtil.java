package com.rmit.healthcare.util;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * SerializationUtil - Utility class for object serialization and persistence
 * Handles saving and loading of application data to/from files
 * 
 * Design Decisions:
 * - Uses Java serialization for object persistence
 * - Implements compression (GZIP) for efficient storage
 * - Provides backup and restore functionality
 * - Thread-safe file operations
 * - Comprehensive error handling and logging
 * 
 * @author RMIT Healthcare System
 */
public class SerializationUtil {
    
    // Default data directory
    private static final String DATA_DIR = "data";
    private static final String BACKUP_DIR = "data/backups";
    private static final String MAIN_DATA_FILE = "healthcare_data.ser";
    private static final String COMPRESSED_SUFFIX = ".gz";
    
    // Date formatter for backup file names
    private static final DateTimeFormatter BACKUP_FORMATTER = 
        DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    
    // Private constructor to prevent instantiation
    private SerializationUtil() {
        throw new AssertionError("SerializationUtil is a utility class and cannot be instantiated");
    }
    
    /**
     * Initialize data directories if they don't exist
     */
    static {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
            Files.createDirectories(Paths.get(BACKUP_DIR));
        } catch (IOException e) {
            System.err.println("Failed to create data directories: " + e.getMessage());
        }
    }
    
    /**
     * Serialize object to file
     * 
     * @param obj Object to serialize
     * @param filename File name (without path)
     * @return true if successful, false otherwise
     */
    public static boolean serializeObject(Object obj, String filename) {
        if (obj == null || filename == null) {
            System.err.println("Cannot serialize null object or to null filename");
            return false;
        }
        
        Path filePath = Paths.get(DATA_DIR, filename);
        
        try (FileOutputStream fileOut = new FileOutputStream(filePath.toString());
             ObjectOutputStream out = new ObjectOutputStream(fileOut)) {
            
            out.writeObject(obj);
            System.out.println("Object serialized to: " + filePath);
            return true;
            
        } catch (IOException e) {
            System.err.println("Serialization failed: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Deserialize object from file
     * 
     * @param filename File name (without path)
     * @param clazz Expected class type
     * @return Deserialized object or null if failed
     */
    @SuppressWarnings("unchecked")
    public static <T> T deserializeObject(String filename, Class<T> clazz) {
        if (filename == null || clazz == null) {
            System.err.println("Cannot deserialize with null filename or class");
            return null;
        }
        
        Path filePath = Paths.get(DATA_DIR, filename);
        
        if (!Files.exists(filePath)) {
            System.out.println("File does not exist: " + filePath);
            return null;
        }
        
        try (FileInputStream fileIn = new FileInputStream(filePath.toString());
             ObjectInputStream in = new ObjectInputStream(fileIn)) {
            
            Object obj = in.readObject();
            
            if (clazz.isInstance(obj)) {
                System.out.println("Object deserialized from: " + filePath);
                return (T) obj;
            } else {
                System.err.println("Deserialized object is not of expected type: " + clazz.getName());
                return null;
            }
            
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Deserialization failed: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Serialize object with compression
     * 
     * @param obj Object to serialize
     * @param filename File name (without path or extension)
     * @return true if successful, false otherwise
     */
    public static boolean serializeCompressed(Object obj, String filename) {
        if (obj == null || filename == null) {
            System.err.println("Cannot serialize null object or to null filename");
            return false;
        }
        
        Path filePath = Paths.get(DATA_DIR, filename + COMPRESSED_SUFFIX);
        
        try (FileOutputStream fileOut = new FileOutputStream(filePath.toString());
             GZIPOutputStream gzipOut = new GZIPOutputStream(fileOut);
             ObjectOutputStream out = new ObjectOutputStream(gzipOut)) {
            
            out.writeObject(obj);
            System.out.println("Object serialized (compressed) to: " + filePath);
            return true;
            
        } catch (IOException e) {
            System.err.println("Compressed serialization failed: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Deserialize compressed object from file
     * 
     * @param filename File name (without path or .gz extension)
     * @param clazz Expected class type
     * @return Deserialized object or null if failed
     */
    @SuppressWarnings("unchecked")
    public static <T> T deserializeCompressed(String filename, Class<T> clazz) {
        if (filename == null || clazz == null) {
            System.err.println("Cannot deserialize with null filename or class");
            return null;
        }
        
        Path filePath = Paths.get(DATA_DIR, filename + COMPRESSED_SUFFIX);
        
        if (!Files.exists(filePath)) {
            System.out.println("Compressed file does not exist: " + filePath);
            return null;
        }
        
        try (FileInputStream fileIn = new FileInputStream(filePath.toString());
             GZIPInputStream gzipIn = new GZIPInputStream(fileIn);
             ObjectInputStream in = new ObjectInputStream(gzipIn)) {
            
            Object obj = in.readObject();
            
            if (clazz.isInstance(obj)) {
                System.out.println("Object deserialized (compressed) from: " + filePath);
                return (T) obj;
            } else {
                System.err.println("Deserialized object is not of expected type: " + clazz.getName());
                return null;
            }
            
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Compressed deserialization failed: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Create backup of main data file
     * 
     * @return Backup filename if successful, null otherwise
     */
    public static String createBackup() {
        Path sourcePath = Paths.get(DATA_DIR, MAIN_DATA_FILE);
        
        if (!Files.exists(sourcePath)) {
            System.out.println("No main data file to backup");
            return null;
        }
        
        String timestamp = LocalDateTime.now().format(BACKUP_FORMATTER);
        String backupFilename = "backup_" + timestamp + ".ser";
        Path backupPath = Paths.get(BACKUP_DIR, backupFilename);
        
        try {
            Files.copy(sourcePath, backupPath);
            System.out.println("Backup created: " + backupPath);
            return backupFilename;
            
        } catch (IOException e) {
            System.err.println("Backup creation failed: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Restore from backup file
     * 
     * @param backupFilename Backup file name
     * @return true if successful, false otherwise
     */
    public static boolean restoreFromBackup(String backupFilename) {
        if (backupFilename == null) {
            System.err.println("Backup filename cannot be null");
            return false;
        }
        
        Path backupPath = Paths.get(BACKUP_DIR, backupFilename);
        
        if (!Files.exists(backupPath)) {
            System.err.println("Backup file does not exist: " + backupPath);
            return false;
        }
        
        Path targetPath = Paths.get(DATA_DIR, MAIN_DATA_FILE);
        
        try {
            // Create backup of current file before restoring
            if (Files.exists(targetPath)) {
                createBackup();
            }
            
            Files.copy(backupPath, targetPath, 
                      java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            System.out.println("Restored from backup: " + backupPath);
            return true;
            
        } catch (IOException e) {
            System.err.println("Restore from backup failed: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * List all backup files
     * 
     * @return List of backup filenames
     */
    public static List<String> listBackups() {
        List<String> backups = new ArrayList<>();
        Path backupDirPath = Paths.get(BACKUP_DIR);
        
        try {
            Files.list(backupDirPath)
                .filter(path -> path.toString().endsWith(".ser"))
                .forEach(path -> backups.add(path.getFileName().toString()));
                
        } catch (IOException e) {
            System.err.println("Failed to list backups: " + e.getMessage());
        }
        
        return backups;
    }
    
    /**
     * Delete old backup files (keep only the most recent N backups)
     * 
     * @param keepCount Number of recent backups to keep
     * @return Number of backups deleted
     */
    public static int cleanupOldBackups(int keepCount) {
        if (keepCount < 0) {
            System.err.println("Keep count must be non-negative");
            return 0;
        }
        
        List<String> backups = listBackups();
        
        if (backups.size() <= keepCount) {
            System.out.println("No old backups to delete");
            return 0;
        }
        
        // Sort backups by name (which includes timestamp)
        backups.sort(String::compareTo);
        
        int deleteCount = backups.size() - keepCount;
        int deleted = 0;
        
        for (int i = 0; i < deleteCount; i++) {
            Path backupPath = Paths.get(BACKUP_DIR, backups.get(i));
            try {
                Files.delete(backupPath);
                deleted++;
                System.out.println("Deleted old backup: " + backups.get(i));
            } catch (IOException e) {
                System.err.println("Failed to delete backup: " + backups.get(i));
            }
        }
        
        return deleted;
    }
    
    /**
     * Check if data file exists
     * 
     * @param filename File name
     * @return true if exists, false otherwise
     */
    public static boolean dataFileExists(String filename) {
        if (filename == null) {
            return false;
        }
        Path filePath = Paths.get(DATA_DIR, filename);
        return Files.exists(filePath);
    }
    
    /**
     * Delete data file
     * 
     * @param filename File name
     * @return true if deleted, false otherwise
     */
    public static boolean deleteDataFile(String filename) {
        if (filename == null) {
            System.err.println("Filename cannot be null");
            return false;
        }
        
        Path filePath = Paths.get(DATA_DIR, filename);
        
        try {
            if (Files.exists(filePath)) {
                Files.delete(filePath);
                System.out.println("Deleted file: " + filePath);
                return true;
            } else {
                System.out.println("File does not exist: " + filePath);
                return false;
            }
        } catch (IOException e) {
            System.err.println("Failed to delete file: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Get file size in bytes
     * 
     * @param filename File name
     * @return File size in bytes or -1 if error
     */
    public static long getFileSize(String filename) {
        if (filename == null) {
            return -1;
        }
        
        Path filePath = Paths.get(DATA_DIR, filename);
        
        try {
            if (Files.exists(filePath)) {
                return Files.size(filePath);
            }
        } catch (IOException e) {
            System.err.println("Failed to get file size: " + e.getMessage());
        }
        
        return -1;
    }
    
    /**
     * Get human-readable file size
     * 
     * @param filename File name
     * @return Formatted file size string
     */
    public static String getFormattedFileSize(String filename) {
        long size = getFileSize(filename);
        
        if (size < 0) {
            return "Unknown";
        }
        
        if (size < 1024) {
            return size + " B";
        } else if (size < 1024 * 1024) {
            return String.format("%.2f KB", size / 1024.0);
        } else if (size < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", size / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", size / (1024.0 * 1024 * 1024));
        }
    }
    
    /**
     * Save multiple objects to a single file
     * 
     * @param objects Array of objects to save
     * @param filename File name
     * @return true if successful, false otherwise
     */
    public static boolean saveMultipleObjects(Object[] objects, String filename) {
        if (objects == null || filename == null) {
            System.err.println("Objects or filename cannot be null");
            return false;
        }
        
        Path filePath = Paths.get(DATA_DIR, filename);
        
        try (FileOutputStream fileOut = new FileOutputStream(filePath.toString());
             ObjectOutputStream out = new ObjectOutputStream(fileOut)) {
            
            out.writeInt(objects.length); // Write count first
            
            for (Object obj : objects) {
                out.writeObject(obj);
            }
            
            System.out.println("Multiple objects saved to: " + filePath);
            return true;
            
        } catch (IOException e) {
            System.err.println("Failed to save multiple objects: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
     * Load multiple objects from a single file
     * 
     * @param filename File name
     * @return Array of objects or null if failed
     */
    public static Object[] loadMultipleObjects(String filename) {
        if (filename == null) {
            System.err.println("Filename cannot be null");
            return null;
        }
        
        Path filePath = Paths.get(DATA_DIR, filename);
        
        if (!Files.exists(filePath)) {
            System.out.println("File does not exist: " + filePath);
            return null;
        }
        
        try (FileInputStream fileIn = new FileInputStream(filePath.toString());
             ObjectInputStream in = new ObjectInputStream(fileIn)) {
            
            int count = in.readInt(); // Read count first
            Object[] objects = new Object[count];
            
            for (int i = 0; i < count; i++) {
                objects[i] = in.readObject();
            }
            
            System.out.println("Multiple objects loaded from: " + filePath);
            return objects;
            
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Failed to load multiple objects: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}