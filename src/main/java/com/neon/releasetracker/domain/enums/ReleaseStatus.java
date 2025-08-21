package com.neon.releasetracker.domain.enums;

/**
 * Release status enumeration.
 * 
 * JSON Serialization: Uses enum constant names (e.g., "CREATED", "IN_DEVELOPMENT") 
 * for API consistency and machine readability. Display names are available via
 * getDisplayName() for UI presentation.
 */
public enum ReleaseStatus {
    CREATED("Created"),
    IN_DEVELOPMENT("In Development"),
    ON_DEV("On DEV"),
    QA_DONE_ON_DEV("QA Done on DEV"),
    ON_STAGING("On staging"),
    QA_DONE_ON_STAGING("QA done on STAGING"),
    ON_PROD("On PROD"),
    DONE("Done");
    
    private final String displayName;
    
    ReleaseStatus(String displayName) {
        this.displayName = displayName;
    }
    
    public String getDisplayName() {
        return displayName;
    }
}