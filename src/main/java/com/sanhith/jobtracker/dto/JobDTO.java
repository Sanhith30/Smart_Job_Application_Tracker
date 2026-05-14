package com.sanhith.jobtracker.dto;

import com.sanhith.jobtracker.entity.JobStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * JobDTO — Data Transfer Object for Job API responses.
 *
 * <p>WHY a DTO instead of returning the Job entity directly?
 * <ol>
 *   <li><strong>Security</strong>: The Job entity holds a full User object
 *       including the BCrypt password hash. We NEVER expose that in API responses.</li>
 *   <li><strong>Decoupling</strong>: If we add an internal field to the Job entity
 *       (e.g., a soft-delete flag), it won't automatically appear in the API response.
 *       We control exactly what the frontend sees.</li>
 *   <li><strong>Serialization control</strong>: We can shape the JSON response
 *       (e.g., add badgeColor from the enum) without polluting the entity.</li>
 * </ol>
 *
 * <p>OOP Principle: <strong>Encapsulation</strong> — the internal data model
 * (entity) is hidden from the external API contract (DTO).
 *
 * @author Sanhith
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobDTO {

    private Long id;
    private String company;
    private String role;
    private JobStatus status;

    // Derived from status enum — sent to frontend so it knows which Bootstrap badge to use
    private String statusDisplayName;
    private String statusBadgeColor;

    private LocalDate appliedDate;
    private String notes;
    private String aiFeedback;
    private Long userId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
