package com.taxease.entity.enums;

/**
 * User Notification Categories.
 */
public enum NotificationType {
    TAX_REMINDER("Tax Filing Reminder"),
    DOCUMENT_VERIFIED("Document Processed"),
    CALCULATION_SAVED("Tax Assessment Saved"),
    SECURITY_ALERT("Security / Login Alert"),
    SYSTEM_ANNOUNCEMENT("System Announcement");

    private final String title;

    NotificationType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}
