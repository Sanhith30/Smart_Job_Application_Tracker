package com.sanhith.jobtracker.service;

import com.sanhith.jobtracker.dto.JobDTO;
import com.sanhith.jobtracker.dto.JobRequest;
import com.sanhith.jobtracker.entity.Job;
import com.sanhith.jobtracker.entity.User;
import com.sanhith.jobtracker.exception.ResourceNotFoundException;
import com.sanhith.jobtracker.repository.JobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * JobService — Core business logic for the job application tracker.
 *
 * <p>This class is the most important service in the application.
 * It handles all CRUD operations for job applications and orchestrates
 * the entity-to-DTO mapping.
 *
 * <p>Design decisions:
 * <ul>
 *   <li><strong>No entity exposure</strong>: Every method returns a {@link JobDTO},
 *       never a raw {@link Job}. The entity stays inside the service boundary.</li>
 *   <li><strong>User ownership checks</strong>: Every job lookup uses
 *       {@code findByIdAndUserId} — a user can NEVER access another user's jobs.</li>
 *   <li><strong>Transactional boundaries</strong>: Class-level {@code readOnly=true}
 *       optimizes read queries; write methods override with {@code @Transactional}.</li>
 * </ul>
 *
 * <p>OOP: <strong>Single Responsibility</strong> — this class does job CRUD.
 * AI feedback lives in {@link AiFeedbackService}.
 * JWT lives in {@code JwtService}.
 *
 * @author Sanhith
 */
@Service
@Transactional(readOnly = true)
public class JobService {

    private static final Logger log = LoggerFactory.getLogger(JobService.class);

    private final JobRepository jobRepository;
    private final UserService userService;

    // Constructor injection — no @Autowired needed (Spring auto-detects single constructor)
    public JobService(JobRepository jobRepository, UserService userService) {
        this.jobRepository = jobRepository;
        this.userService   = userService;
    }

    /**
     * Resolves a username to a userId. Called by JobController to extract
     * the userId from the JWT principal's username.
     *
     * @param username the authenticated user's username
     * @return the user's primary key ID
     */
    public Long getUserIdByUsername(String username) {
        return userService.findByUsername(username).getId();
    }

    // ==========================================================================
    // READ OPERATIONS
    // ==========================================================================

    /**
     * Returns all job applications for the authenticated user, newest first.
     * Maps each Job entity to a JobDTO before returning.
     *
     * @param userId the authenticated user's ID (extracted from JWT in controller)
     * @return list of JobDTOs, ordered by applied_date DESC
     */
    public List<JobDTO> getAllJobsForUser(Long userId) {
        log.info("Fetching all jobs for userId: {}", userId);

        return jobRepository.findByUserIdOrderByAppliedDateDesc(userId)
                .stream()
                .map(this::toDTO)          // method reference — clean and testable
                .collect(Collectors.toList());
    }

    /**
     * Returns a single job by ID, verifying it belongs to the requesting user.
     *
     * @param jobId  the job's primary key
     * @param userId the authenticated user's ID
     * @return the matching JobDTO
     * @throws ResourceNotFoundException if job doesn't exist OR belongs to another user
     */
    public JobDTO getJobById(Long jobId, Long userId) {
        log.info("Fetching job id: {} for userId: {}", jobId, userId);

        Job job = jobRepository.findByIdAndUserId(jobId, userId)
                .orElseThrow(() -> ResourceNotFoundException.forJob(jobId));

        return toDTO(job);
    }

    /**
     * Returns a count of jobs grouped by status for the dashboard stats bar.
     * Uses a single native SQL GROUP BY query (one DB round-trip, not four).
     *
     * @param userId the authenticated user's ID
     * @return map of status name to count, e.g. {"APPLIED": 3, "OFFER": 1}
     */
    public Map<String, Long> getStatusSummary(Long userId) {
        log.info("Fetching status summary for userId: {}", userId);

        List<Object[]> results = jobRepository.countJobsByStatusForUser(userId);

        Map<String, Long> summary = new HashMap<>();
        for (Object[] row : results) {
            String status = (String) row[0];
            Long   count  = ((Number) row[1]).longValue();
            summary.put(status, count);
        }
        return summary;
    }

    /**
     * Searches jobs by keyword (matches company or role, case-insensitive).
     *
     * @param userId  the authenticated user's ID
     * @param keyword the search term
     * @return filtered list of JobDTOs
     */
    public List<JobDTO> searchJobs(Long userId, String keyword) {
        log.info("Searching jobs for userId: {} with keyword: '{}'", userId, keyword);

        return jobRepository.searchJobsByKeyword(userId, keyword)
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    // ==========================================================================
    // WRITE OPERATIONS
    // ==========================================================================

    /**
     * Creates a new job application for the authenticated user.
     *
     * <p>Maps the incoming {@link JobRequest} DTO to a {@link Job} entity,
     * links it to the User, persists it, and returns the saved DTO.
     *
     * @param request the job data from the frontend
     * @param userId  the authenticated user's ID
     * @return the created JobDTO (with generated ID and timestamps)
     */
    @Transactional
    public JobDTO createJob(JobRequest request, Long userId) {
        log.info("Creating new job application for userId: {}, company: {}",
                userId, request.getCompany());

        // Load the user entity to set the FK relationship
        User user = userService.findById(userId);

        // Build entity from DTO — no business logic in entity itself
        Job job = Job.builder()
                .user(user)
                .company(request.getCompany())
                .role(request.getRole())
                .status(request.getStatus() != null ? request.getStatus() : com.sanhith.jobtracker.entity.JobStatus.APPLIED)
                .appliedDate(request.getAppliedDate())
                .notes(request.getNotes())
                .build();

        Job savedJob = jobRepository.save(job);
        log.info("Created job with id: {} for userId: {}", savedJob.getId(), userId);
        return toDTO(savedJob);
    }

    /**
     * Updates an existing job application (status, notes, company, role, date).
     *
     * <p>Pattern: Load → Mutate → Save (never delete and re-insert).
     * This preserves the original createdAt timestamp and the aiFeedback field.
     *
     * @param jobId   the job to update
     * @param request the updated fields
     * @param userId  the authenticated user's ID (ownership check)
     * @return the updated JobDTO
     * @throws ResourceNotFoundException if job not found or not owned by user
     */
    @Transactional
    public JobDTO updateJob(Long jobId, JobRequest request, Long userId) {
        log.info("Updating job id: {} for userId: {}", jobId, userId);

        // findByIdAndUserId ensures user can only update their OWN jobs
        Job job = jobRepository.findByIdAndUserId(jobId, userId)
                .orElseThrow(() -> ResourceNotFoundException.forJob(jobId));

        // Mutate only the fields the user is allowed to change
        // aiFeedback is NOT updatable here (only via the /feedback endpoint)
        job.setCompany(request.getCompany());
        job.setRole(request.getRole());
        job.setStatus(request.getStatus() != null ? request.getStatus() : job.getStatus());
        job.setAppliedDate(request.getAppliedDate());
        job.setNotes(request.getNotes());

        // save() on a managed entity triggers an UPDATE (not INSERT)
        Job updatedJob = jobRepository.save(job);
        log.info("Updated job id: {} successfully", jobId);
        return toDTO(updatedJob);
    }

    /**
     * Deletes a job application. Verifies ownership before deletion.
     *
     * @param jobId  the job to delete
     * @param userId the authenticated user's ID
     * @throws ResourceNotFoundException if job not found or not owned by user
     */
    @Transactional
    public void deleteJob(Long jobId, Long userId) {
        log.info("Deleting job id: {} for userId: {}", jobId, userId);

        // Must verify ownership before delete — don't just call deleteById(jobId)
        if (!jobRepository.existsByIdAndUserId(jobId, userId)) {
            log.error("Delete failed: job id: {} not found for userId: {}", jobId, userId);
            throw ResourceNotFoundException.forJob(jobId);
        }

        jobRepository.deleteById(jobId);
        log.info("Deleted job id: {} for userId: {}", jobId, userId);
    }

    /**
     * Updates ONLY the AI feedback field of a job.
     * Called by AiFeedbackService after getting the Claude API response.
     * Uses a targeted JPQL UPDATE to avoid loading/saving the entire entity.
     *
     * @param jobId      the job to update
     * @param aiFeedback the resume tip string from Claude API
     * @param userId     the authenticated user's ID
     * @return the updated JobDTO with aiFeedback populated
     */
    @Transactional
    public JobDTO saveAiFeedback(Long jobId, String aiFeedback, Long userId) {
        log.info("Saving AI feedback for job id: {}", jobId);

        // Ownership check first
        if (!jobRepository.existsByIdAndUserId(jobId, userId)) {
            throw ResourceNotFoundException.forJob(jobId);
        }

        // Targeted update — only the ai_feedback column is written
        jobRepository.updateAiFeedback(jobId, aiFeedback);

        // Return the fresh state (post-update)
        return getJobById(jobId, userId);
    }

    // ==========================================================================
    // ENTITY <-> DTO MAPPING (private helper)
    // ==========================================================================

    /**
     * Converts a Job entity to a JobDTO.
     *
     * <p>This is a private helper — mapping is an implementation detail of the
     * service, not a public contract. If mapping grows complex, extract it to
     * a dedicated JobMapper class (MapStruct pattern).
     *
     * <p>Key: the User's password hash is NEVER copied to the DTO.
     * Only the userId (a safe foreign key) is included.
     *
     * @param job the entity to convert
     * @return the corresponding JobDTO
     */
    private JobDTO toDTO(Job job) {
        return JobDTO.builder()
                .id(job.getId())
                .company(job.getCompany())
                .role(job.getRole())
                .status(job.getStatus())
                // Enrich with display metadata from the enum
                .statusDisplayName(job.getStatus().getDisplayName())
                .statusBadgeColor(job.getStatus().getBadgeColor())
                .appliedDate(job.getAppliedDate())
                .notes(job.getNotes())
                .aiFeedback(job.getAiFeedback())
                // Only expose the user's ID, never the User object
                .userId(job.getUser().getId())
                .createdAt(job.getCreatedAt())
                .updatedAt(job.getUpdatedAt())
                .build();
    }
}
