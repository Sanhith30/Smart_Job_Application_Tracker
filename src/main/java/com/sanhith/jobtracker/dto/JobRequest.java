package com.sanhith.jobtracker.dto;

import com.sanhith.jobtracker.entity.JobStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * JobRequest — DTO for creating (POST) and updating (PUT) job applications.
 *
 * <p>Separating the "request" DTO from the "response" DTO (JobDTO) is
 * a best practice because:
 * <ul>
 *   <li>Users should not be able to set fields like id, createdAt, userId, aiFeedback</li>
 *   <li>Validation annotations belong on the request DTO — not the response DTO</li>
 *   <li>The two objects may evolve independently over time</li>
 * </ul>
 *
 * <p>Bean Validation annotations (from jakarta.validation) are evaluated
 * when the controller uses {@code @Valid} on the request body parameter.
 *
 * @author Sanhith
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobRequest {

    @NotBlank(message = "Company name is required")
    @Size(max = 150, message = "Company name must not exceed 150 characters")
    private String company;

    @NotBlank(message = "Job role is required")
    @Size(max = 150, message = "Role must not exceed 150 characters")
    private String role;

    // Status is optional on create (defaults to APPLIED in entity)
    // Required on PUT /api/jobs/{id} for status updates
    private JobStatus status;

    @NotNull(message = "Applied date is required")
    private LocalDate appliedDate;

    // Optional — user may or may not add notes
    private String notes;
}
