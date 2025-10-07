package com.rmit.healthcare.model;

import java.io.Serializable;
import java.util.*;

/**
 * Ward class containing multiple rooms.
 * Design Decision: Hierarchical structure for bed management.
 * Implements bed allocation algorithm considering medical requirements.
 */
public class Ward implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String wardId;
    private String wardName;
    private String wardType;  // Added
    private int floor;        // Added
    private String description; // Added
    private List<Room> rooms;
    
    public Ward() {
        this.rooms = new ArrayList<>();
    }
    
    // Added constructor for compatibility
    public Ward(String wardId, String wardName, String wardType, int floor) {
        this.wardId = wardId;
        this.wardName = wardName;
        this.wardType = wardType;
        this.floor = floor;
        this.rooms = new ArrayList<>();
    }
    
    public void addRoom(Room room) {
        rooms.add(room);
    }
    
    public Bed findAvailableBed(String gender, boolean needsIsolation) {
        // Priority: Try to find suitable room
        for (Room room : rooms) {
            Bed availableBed = room.getAvailableBed(gender, needsIsolation);
            if (availableBed != null) {
                return availableBed;
            }
        }
        return null;
    }
    
    public Room getRoomById(String roomId) {
        return rooms.stream()
                    .filter(room -> room.getRoomId().equals(roomId))
                    .findFirst()
                    .orElse(null);
    }
    
    public int getTotalBeds() {
        return rooms.stream().mapToInt(Room::getCapacity).sum();
    }
    
    public int getOccupiedBeds() {
        return rooms.stream().mapToInt(Room::getOccupiedCount).sum();
    }
    
    // Getters
    public String getWardId() { return wardId; }
    public String getWardName() { return wardName; }
    public String getWardType() { return wardType; }
    public int getFloor() { return floor; }
    public String getDescription() { return description; }
    public List<Room> getRooms() { return new ArrayList<>(rooms); }
    
    // Added Setters for BedDAO compatibility
    public void setWardId(String wardId) {
        this.wardId = wardId;
    }
    
    public void setWardName(String wardName) {
        this.wardName = wardName;
    }
    
    public void setWardType(String wardType) {
        this.wardType = wardType;
    }
    
    public void setFloor(int floor) {
        this.floor = floor;
    }
    
    public void setDescription(String description) {
        this.description = description;
    }
    
    public void setRooms(List<Room> rooms) {
        this.rooms = rooms;
    }
}