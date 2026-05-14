package com.sanhith.jobtracker.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Job — JPA Entity mapped to the {@code jobs} table in MySQL.
 *
 * <p>This is the central entity of the entire application. It represents
 * one job application logged by a user, including its status lifecycle,
 * personal notes, and AI-generated resume feedback from Claude API.
 *
 * <p>OOP Principles Applied:
 * <ul>
 *   <li><strong>Encapsulation</strong>: All fields private, controlled via getters/setters.</li>
 *   <li><strong>Composition over Inheritance</strong>: Job HAS-A User (via ManyToOne FK),
 *       rather than extending User — correct use of object relationships.</li>
 *   <li><strong>Single Responsibility</strong>: Entity is a pure data holder.
 *       Status transitions and AI calls live in the Service layer.</li>
 * </ul>
 *
 * @author Sanhith
 */
@Entity
@Table(
    name = "jobs",
    indexes = {
        // These mirror the CREATE INDEX statements in schema.sql
        @Index(name = "idx_jobs_user_id", columnList = "user_id"),
        @Index(name = "idx_jobs_status",  columnList = "status")
    }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Job {

    // ---- PRIMARY KEY ----
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ---- RELATIONSHIP: Many Jobs → One User ----
    /**
     * The user who owns this job application.
     *
     * <p>{@code @ManyToOne(fetch = LAZY)} — Hibernate won't load the full User
     * object unless explicitly accessed. Prevents unnecessary DB queries.
     * <p>{@code @JoinColumn} — tells Hibernate the FK column name is "user_id".
     * Without this, Hibernate would generate a name like "user_id" anyway,
     * but being explicit is a best practice (no magic / surprise column names).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_jobs_user"))
    private User user;

    // ---- COLUMNS ----

    @NotBlank(message = "Company name is required")
    @Size(max = 150, message = "Company name must not exceed 150 characters")
    @Column(name = "company", nullable = false, length = 150)
    private String company;

    @NotBlank(message = "Job role is required")
    @Size(max = 150, message = "Role must not exceed 150 characters")
    @Column(name = "role", nullable = false, length = 150)
    private String role;

    /**
     * Application status — stored as a VARCHAR string in MySQL.
     *
     * <p>{@code EnumType.STRING} stores the enum NAME (e.g., "APPLIED") in the DB.
     * Using {@code EnumType.ORDINAL} (the default) is fragile — if you reorder
     * enum values, all existing data breaks. Always use STRING.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private JobStatus status = JobStatus.APPLIED;

    @NotNull(message = "Applied date is required")
    @Column(name = "applied_date", nullable = false)
    private LocalDate appliedDate;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    /**
     * Stores the Claude API response for resume tips.
     * Populated lazily — only when the user clicks "Get AI Feedback".
     * Persisted so repeated clicks don't re-call the API (saves quota).
     */
    @Column(name = "ai_feedback", columnDefinition = "TEXT")
    private String aiFeedback;

    // ---- AUDIT FIELDS ----

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // ---- LIFECYCLE HOOKS ----

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        // Default status if somehow null at persist time
        if (this.status == null) {
            this.status = JobStatus.APPLIED;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
