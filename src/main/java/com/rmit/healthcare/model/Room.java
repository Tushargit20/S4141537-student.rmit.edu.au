package com.rmit.healthcare.model;

import java.io.Serializable;
import java.util.*;

/**
 * Room class containing multiple beds.
 * Design Decision: Composite pattern for hierarchical bed management.
 * Enforces gender segregation and isolation rules.
 */
public class Room implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String roomId;
    private String wardId;
    private List<Bed> beds;
    private int capacity;
    private boolean isIsolationRoom;
    
    public Room(String roomId, String wardId, int numberOfBeds) {
        this.roomId = roomId;
        this.wardId = wardId;
        this.capacity = numberOfBeds;
        this.beds = new ArrayList<>();
        this.isIsolationRoom = (numberOfBeds == 1); // Single bed rooms for isolation
        
        // Create beds
        for (int i = 1; i <= numberOfBeds; i++) {
            String bedId = String.format("%s-%s-B%d", wardId, roomId, i);
            beds.add(new Bed(bedId, roomId, wardId));
        }
    }
    
    public Bed getAvailableBed(String patientGender, boolean needsIsolation) {
        // Check if room is suitable
        if (needsIsolation && !isIsolationRoom) {
            return null; // Need isolation but room is not suitable
        }
        
        if (!needsIsolation && isIsolationRoom && getOccupiedCount() > 0) {
            return null; // Don't mix isolation and regular patients
        }
        
        // Check gender compatibility
        if (getOccupiedCount() > 0 && !isIsolationRoom) {
            String currentGender = getRoomGender();
            if (currentGender != null && !currentGender.equals(patientGender)) {
                return null; // Gender mismatch
            }
        }
        
        // Find available bed
        return beds.stream()
                   .filter(bed -> bed.isAvailable() && !bed.isOccupied())
                   .findFirst()
                   .orElse(null);
    }
    
    private String getRoomGender() {
        return beds.stream()
                   .filter(Bed::isOccupied)
                   .map(bed -> bed.getOccupant().getGender())
                   .findFirst()
                   .orElse(null);
    }
    
    public int getOccupiedCount() {
        return (int) beds.stream().filter(Bed::isOccupied).count();
    }
    
    public int getAvailableCount() {
        return (int) beds.stream()
                         .filter(bed -> bed.isAvailable() && !bed.isOccupied())
                         .count();
    }
    
    // Getters
    public String getRoomId() { return roomId; }
    public String getWardId() { return wardId; }
    public List<Bed> getBeds() { return new ArrayList<>(beds); }
    public int getCapacity() { return capacity; }
    public boolean isIsolationRoom() { return isIsolationRoom; }
    
    public Bed getBedById(String bedId) {
        return beds.stream()
                   .filter(bed -> bed.getBedId().equals(bedId))
                   .findFirst()
                   .orElse(null);
    }
}