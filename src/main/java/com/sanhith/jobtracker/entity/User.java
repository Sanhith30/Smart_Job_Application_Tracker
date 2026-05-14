package com.sanhith.jobtracker.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * User — JPA Entity mapped to the {@code users} table in MySQL.
 *
 * <p>OOP Principles Applied:
 * <ul>
 *   <li><strong>Encapsulation</strong>: All fields are private; access is via
 *       Lombok-generated getters/setters. The password field is never exposed
 *       in JSON responses (handled at DTO layer).</li>
 *   <li><strong>Single Responsibility</strong>: This class is ONLY a data
 *       model. No business logic lives here — that belongs in UserService.</li>
 * </ul>
 *
 * <p>Lombok annotations used:
 * <ul>
 *   <li>{@code @Data}         — generates getters, setters, equals, hashCode, toString</li>
 *   <li>{@code @Builder}      — enables fluent object construction (User.builder()...build())</li>
 *   <li>{@code @NoArgsConstructor} — JPA requires a no-arg constructor</li>
 *   <li>{@code @AllArgsConstructor} — needed by @Builder</li>
 * </ul>
 *
 * @author Sanhith
 */
@Entity
@Table(
    name = "users",
    // DB-level unique constraints (mirrors schema.sql — belt-and-suspenders approach)
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_users_username", columnNames = "username"),
        @UniqueConstraint(name = "uk_users_email",    columnNames = "email")
    }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {

    // ---- PRIMARY KEY ----
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // AUTO_INCREMENT in MySQL
    private Long id;

    // ---- COLUMNS ----

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50, message = "Username must be between 3 and 50 characters")
    @Column(name = "username", nullable = false, length = 50)
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    @Column(name = "email", nullable = false, length = 100)
    private String email;

    @NotBlank(message = "Password is required")
    @Column(name = "password", nullable = false, length = 255)
    // NOTE: This stores the BCrypt hash, not the raw password.
    // The raw password is NEVER stored or logged anywhere.
    private String password;

    @Column(name = "role", nullable = false, length = 20)
    @Builder.Default  // ensures 'USER' is the default even when using builder pattern
    private String role = "USER";

    // ---- AUDIT FIELDS ----

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // ---- RELATIONSHIP ----
    /**
     * One user → many job applications.
     *
     * <p>{@code mappedBy = "user"} — the "user" field in Job entity owns the FK.
     * <p>{@code CascadeType.ALL} — deleting a User also deletes all their Jobs.
     * <p>{@code orphanRemoval = true} — if a Job is removed from this list,
     *     it's also deleted from the DB (no orphan rows).
     * <p>{@code FetchType.LAZY} — Jobs are NOT loaded from DB until explicitly
     *     accessed. Critical for performance (avoid N+1 query problem).
     */
    @OneToMany(
        mappedBy      = "user",
        cascade       = CascadeType.ALL,
        orphanRemoval = true,
        fetch         = FetchType.LAZY
    )
    @Builder.Default
    private List<Job> jobs = new ArrayList<>();

    // ---- LIFECYCLE HOOKS ----

    /**
     * Called by JPA before INSERT. Sets created/updated timestamps.
     * This is cleaner than setting timestamps in service layer.
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Called by JPA before UPDATE. Refreshes the updated timestamp.
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
