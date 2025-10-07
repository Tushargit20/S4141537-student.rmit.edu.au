package com.rmit.healthcare.model;

import java.io.Serializable;

/**
 * Bed class representing individual beds in rooms.
 * Design Decision: Encapsulates bed state and patient assignment logic.
 * Ensures thread-safe operations for concurrent access.
 */
public class Bed implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String bedId;
    private String roomId;
    private String wardId;
    private Patient occupant;
    private boolean isOccupied;
    private boolean isAvailable; // Can be set false for maintenance
    
    public Bed(String bedId, String roomId, String wardId) {
        this.bedId = bedId;
        this.roomId = roomId;
        this.wardId = wardId;
        this.isOccupied = false;
        this.isAvailable = true;
    }
    
    public synchronized void assignPatient(Patient patient) {
        if (!isAvailable) {
            throw new IllegalStateException("Bed " + bedId + " is not available");
        }
        if (isOccupied) {
            throw new IllegalStateException("Bed " + bedId + " is already occupied");
        }
        this.occupant = patient;
        this.isOccupied = true;
        patient.setCurrentBedId(bedId);
    }
    
    public synchronized Patient removePatient() {
        Patient temp = occupant;
        if (temp != null) {
            temp.setCurrentBedId(null);
        }
        occupant = null;
        isOccupied = false;
        return temp;
    }
    
    // Getters
    public String getBedId() { return bedId; }
    public String getRoomId() { return roomId; }
    public String getWardId() { return wardId; }
    public Patient getOccupant() { return occupant; }
    public boolean isOccupied() { return isOccupied; }
    public boolean isAvailable() { return isAvailable; }
    
    // Setters
    public void setAvailable(boolean available) {
        if (!available && isOccupied) {
            throw new IllegalStateException("Cannot make occupied bed unavailable");
        }
        this.isAvailable = available;
    }
    
    @Override
    public String toString() {
        return String.format("Bed[%s, Room=%s, Ward=%s, Occupied=%b]", 
            bedId, roomId, wardId, isOccupied);
    }
}