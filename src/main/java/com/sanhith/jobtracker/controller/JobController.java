package com.sanhith.jobtracker.controller;

import com.sanhith.jobtracker.dto.JobDTO;
import com.sanhith.jobtracker.dto.JobRequest;
import com.sanhith.jobtracker.service.AiFeedbackService;
import com.sanhith.jobtracker.service.JobService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * JobController — REST API for job application CRUD + AI feedback.
 *
 * <p>All endpoints require a valid JWT token (enforced by Spring Security filter chain).
 * The authenticated user's ID is extracted from the JWT via {@code @AuthenticationPrincipal}.
 *
 * <p>REST API:
 * <pre>
 * GET    /api/jobs                → list all jobs for logged-in user
 * GET    /api/jobs/{id}           → get single job
 * POST   /api/jobs                → create new job application
 * PUT    /api/jobs/{id}           → update status / notes
 * DELETE /api/jobs/{id}           → delete application
 * GET    /api/jobs/{id}/feedback  → call AI API, return and save resume tip
 * GET    /api/jobs/stats          → job counts by status (dashboard)
 * GET    /api/jobs/search?q=term  → search by company or role
 * </pre>
 *
 * <p>Key pattern: {@code @AuthenticationPrincipal UserDetails userDetails}
 * injects the currently authenticated user from the Spring Security context.
 * We get the userId from their username via UserService.
 *
 * @author Sanhith
 */
@RestController
@RequestMapping("/api/jobs")
@CrossOrigin(origins = "*")
public class JobController {

    private static final Logger log = LoggerFactory.getLogger(JobController.class);

    private final JobService       jobService;
    private final AiFeedbackService aiFeedbackService;

    public JobController(JobService jobService, AiFeedbackService aiFeedbackService) {
        this.jobService        = jobService;
        this.aiFeedbackService = aiFeedbackService;
    }

    // ==========================================================================
    // HELPER: Extract userId from JWT principal
    // ==========================================================================

    /**
     * Spring Security sets the authenticated user in the security context after
     * the JwtAuthFilter validates the token. {@code @AuthenticationPrincipal}
     * injects that user here. We extract the userId from the username.
     *
     * <p>In a larger app, you'd store the userId directly in the JWT claims.
     * For clarity here, we look it up by username — one extra query, very fast.
     */
    private Long getUserId(UserDetails userDetails) {
        // The username from JWT maps to the users.username column
        // We call the service to get the full User including their ID
        return jobService.getUserIdByUsername(userDetails.getUsername());
    }

    // ==========================================================================
    // GET /api/jobs — List all jobs
    // ==========================================================================

    /**
     * Returns all job applications for the authenticated user.
     * The user only sees their own jobs — enforced in the service layer.
     *
     * @param userDetails injected by Spring Security from validated JWT
     * @return 200 OK with list of JobDTOs
     */
    @GetMapping
    public ResponseEntity<List<JobDTO>> getAllJobs(
            @AuthenticationPrincipal UserDetails userDetails) {

        log.info("GET /api/jobs called by user: {}", userDetails.getUsername());
        Long userId = getUserId(userDetails);
        List<JobDTO> jobs = jobService.getAllJobsForUser(userId);
        return ResponseEntity.ok(jobs);
    }

    // ==========================================================================
    // GET /api/jobs/{id} — Get single job
    // ==========================================================================

    /**
     * Returns a single job by ID.
     * Service verifies the job belongs to the requesting user.
     *
     * @param id          the job's primary key (from URL path)
     * @param userDetails the authenticated user
     * @return 200 OK with JobDTO, or 404 if not found / not owned
     */
    @GetMapping("/{id}")
    public ResponseEntity<JobDTO> getJobById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.info("GET /api/jobs/{} called by user: {}", id, userDetails.getUsername());
        Long userId = getUserId(userDetails);
        JobDTO job = jobService.getJobById(id, userId);
        return ResponseEntity.ok(job);
    }

    // ==========================================================================
    // GET /api/jobs/stats — Dashboard status counts
    // ==========================================================================

    /**
     * Returns job counts grouped by status for the dashboard stats bar.
     * Example: {"APPLIED": 3, "INTERVIEW": 2, "OFFER": 1, "REJECTED": 0}
     *
     * @param userDetails the authenticated user
     * @return 200 OK with map of status → count
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Long>> getStatusStats(
            @AuthenticationPrincipal UserDetails userDetails) {

        log.info("GET /api/jobs/stats called by user: {}", userDetails.getUsername());
        Long userId = getUserId(userDetails);
        Map<String, Long> stats = jobService.getStatusSummary(userId);
        return ResponseEntity.ok(stats);
    }

    // ==========================================================================
    // GET /api/jobs/search?q=keyword — Search jobs
    // ==========================================================================

    /**
     * Searches jobs by company name or role (case-insensitive).
     *
     * @param keyword     the search term from query param ?q=...
     * @param userDetails the authenticated user
     * @return 200 OK with filtered list
     */
    @GetMapping("/search")
    public ResponseEntity<List<JobDTO>> searchJobs(
            @RequestParam(name = "q") String keyword,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.info("GET /api/jobs/search?q='{}' called by user: {}", keyword, userDetails.getUsername());
        Long userId = getUserId(userDetails);
        List<JobDTO> results = jobService.searchJobs(userId, keyword);
        return ResponseEntity.ok(results);
    }

    // ==========================================================================
    // POST /api/jobs — Create new job application
    // ==========================================================================

    /**
     * Creates a new job application for the authenticated user.
     *
     * <p>{@code @Valid} triggers Bean Validation on the request body.
     * If any @NotBlank or @NotNull constraint fails, Spring automatically
     * returns 400 Bad Request via GlobalExceptionHandler.
     *
     * @param request     validated job data from request body
     * @param userDetails the authenticated user
     * @return 201 Created with the saved JobDTO
     */
    @PostMapping
    public ResponseEntity<JobDTO> createJob(
            @Valid @RequestBody JobRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.info("POST /api/jobs called by user: {}, company: {}",
                userDetails.getUsername(), request.getCompany());
        Long userId = getUserId(userDetails);
        JobDTO createdJob = jobService.createJob(request, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdJob);
    }

    // ==========================================================================
    // PUT /api/jobs/{id} — Update job
    // ==========================================================================

    /**
     * Updates an existing job application.
     * Only the owner can update — service enforces this.
     *
     * @param id          the job to update (URL path variable)
     * @param request     the updated fields (request body)
     * @param userDetails the authenticated user
     * @return 200 OK with updated JobDTO
     */
    @PutMapping("/{id}")
    public ResponseEntity<JobDTO> updateJob(
            @PathVariable Long id,
            @Valid @RequestBody JobRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.info("PUT /api/jobs/{} called by user: {}", id, userDetails.getUsername());
        Long userId = getUserId(userDetails);
        JobDTO updatedJob = jobService.updateJob(id, request, userId);
        return ResponseEntity.ok(updatedJob);
    }

    // ==========================================================================
    // DELETE /api/jobs/{id} — Delete job
    // ==========================================================================

    /**
     * Deletes a job application.
     * Returns 204 No Content — correct HTTP semantics for a successful delete
     * (the resource no longer exists, so there's nothing to return in the body).
     *
     * @param id          the job to delete
     * @param userDetails the authenticated user
     * @return 204 No Content
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteJob(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.info("DELETE /api/jobs/{} called by user: {}", id, userDetails.getUsername());
        Long userId = getUserId(userDetails);
        jobService.deleteJob(id, userId);
        return ResponseEntity.noContent().build(); // 204 No Content
    }

    // ==========================================================================
    // GET /api/jobs/{id}/feedback — AI Resume Tips
    // ==========================================================================

    /**
     * Calls the Anthropic Claude API to get 3 resume bullet point tips
     * for the job's role and company. Saves the result to the database
     * so repeat clicks don't waste API quota.
     *
     * <p>If aiFeedback is already set on the job (from a previous call),
     * the service returns it directly without calling the API again.
     *
     * @param id          the job to get feedback for
     * @param userDetails the authenticated user
     * @return 200 OK with updated JobDTO (aiFeedback field populated)
     */
    @GetMapping("/{id}/feedback")
    public ResponseEntity<JobDTO> getAiFeedback(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        log.info("GET /api/jobs/{}/feedback called by user: {}", id, userDetails.getUsername());
        Long userId = getUserId(userDetails);

        // First get the job to extract company and role for the prompt
        JobDTO job = jobService.getJobById(id, userId);

        // Return cached AI feedback if it already exists (avoid repeated API calls)
        if (job.getAiFeedback() != null && !job.getAiFeedback().isBlank()) {
            log.info("Returning cached AI feedback for job id: {}", id);
            return ResponseEntity.ok(job);
        }

        // Call Claude API for fresh feedback
        String feedback = aiFeedbackService.getResumeFeedback(job.getCompany(), job.getRole());

        // Persist the feedback and return the updated job
        JobDTO updatedJob = jobService.saveAiFeedback(id, feedback, userId);
        return ResponseEntity.ok(updatedJob);
    }
}
