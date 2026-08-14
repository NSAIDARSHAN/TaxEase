package com.taxease.entity.enums;

/**
 * Status of uploaded tax documents in the vault.
 */
public enum UploadStatus {
    PENDING("Uploaded, pending verification"),
    VERIFIED("Verified by user or parser"),
    REJECTED("Invalid or corrupted file"),
    ARCHIVED("Archived file");

    private final String description;

    UploadStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
