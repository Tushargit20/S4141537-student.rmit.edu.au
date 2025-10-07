// ============= ActionLog.java =============
package com.rmit.healthcare.model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.util.Date;

/**
 * Logs all actions performed in the system for audit.
 * Design Decision: Complete audit trail for compliance.
 */
public class ActionLog implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String logId;
    private Date timestamp;
    private String staffId;
    private String action;
    private String entityType; // "PATIENT", "BED", "PRESCRIPTION", etc.
    private String entityId;
    private String details;
    private String ipAddress;
    
    public ActionLog(String logId, String staffId, String action, 
                    String entityType, String entityId, String details) {
        this.logId = logId;
        this.timestamp = new Date();
        this.staffId = staffId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.details = details;
    }
    
    // Getters
    public String getLogId() { return logId; }
    public Date getTimestamp() { return timestamp; }
    public String getStaffId() { return staffId; }
    public String getAction() { return action; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public String getDetails() { return details; }
    public String getIpAddress() { return ipAddress; }
    
    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }
    
    @Override
    public String toString() {
        return String.format("[%s] %s performed %s on %s(%s): %s",
            timestamp, staffId, action, entityType, entityId, details);
    }

	public void setTimestamp(Timestamp timestamp2) {
		// TODO Auto-generated method stub
		
	}
}