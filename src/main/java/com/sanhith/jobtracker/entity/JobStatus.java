package com.sanhith.jobtracker.entity;

/**
 * JobStatus — Enum representing the lifecycle of a job application.
 *
 * <p>Using an enum instead of a plain String gives us:
 * <ul>
 *   <li>Compile-time safety — typos like "APPLYED" are impossible</li>
 *   <li>IDE auto-complete and refactoring support</li>
 *   <li>Cleaner switch expressions in service logic</li>
 * </ul>
 *
 * <p>This enum is stored in the DB as a String via
 * {@code @Enumerated(EnumType.STRING)} in the Job entity.
 * MySQL also enforces this via its ENUM column type (double safety net).
 *
 * <p>OOP Principle: <strong>Encapsulation</strong> — the display label
 * and badge color (used by the frontend) are encapsulated inside the enum,
 * not scattered across JS files or HTML templates.
 *
 * @author Sanhith
 */
public enum JobStatus {

    APPLIED("Applied", "secondary"),
    INTERVIEW("Interview", "primary"),
    OFFER("Offer", "success"),
    REJECTED("Rejected", "danger");

    // Display-friendly label for UI rendering
    private final String displayName;

    // Bootstrap badge color class (sent to frontend as metadata)
    private final String badgeColor;

    // Private constructor — enum values are self-contained
    JobStatus(String displayName, String badgeColor) {
        this.displayName = displayName;
        this.badgeColor  = badgeColor;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getBadgeColor() {
        return badgeColor;
    }
}
