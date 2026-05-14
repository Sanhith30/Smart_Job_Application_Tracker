package com.sanhith.jobtracker.repository;

import com.sanhith.jobtracker.entity.Job;
import com.sanhith.jobtracker.entity.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * JobRepository — Spring Data JPA Repository for the {@link Job} entity.
 *
 * <p>This interface demonstrates three types of Spring Data JPA queries:
 * <ol>
 *   <li><strong>Query Derivation</strong>: Method name → SQL (findByUserId)</li>
 *   <li><strong>JPQL @Query</strong>: Object-oriented query language using entity names</li>
 *   <li><strong>Native @Query</strong>: Raw SQL for complex queries or DB-specific features</li>
 * </ol>
 *
 * <p>JD Keyword Coverage: Spring Data JPA, JDBC, SQL CRUD, entity relationships.
 *
 * @author Sanhith
 */
@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    // ==============================================================
    // 1. QUERY DERIVATION — method name IS the query
    //    No @Query annotation needed — Spring generates SQL automatically
    // ==============================================================

    /**
     * Retrieves all job applications for a specific user, ordered by most recent first.
     * Used by GET /api/jobs (the main dashboard list).
     *
     * <p>Generated SQL:
     * {@code SELECT * FROM jobs WHERE user_id = ? ORDER BY applied_date DESC}
     *
     * @param userId the ID of the authenticated user
     * @return list of jobs, newest applied_date first
     */
    List<Job> findByUserIdOrderByAppliedDateDesc(Long userId);

    /**
     * Finds a specific job that belongs to a specific user.
     * The "AND" in the method name generates a WHERE clause with both conditions.
     * This prevents users from accessing each other's jobs (security critical!).
     *
     * <p>Generated SQL:
     * {@code SELECT * FROM jobs WHERE id = ? AND user_id = ?}
     *
     * @param id     the job ID
     * @param userId the requesting user's ID
     * @return Optional<Job> — empty if job doesn't exist OR belongs to someone else
     */
    Optional<Job> findByIdAndUserId(Long id, Long userId);

    /**
     * Counts jobs by status for a specific user (used in dashboard stats).
     *
     * <p>Generated SQL:
     * {@code SELECT COUNT(*) FROM jobs WHERE user_id = ? AND status = ?}
     *
     * @param userId the user's ID
     * @param status the status to count
     * @return count of jobs with this status
     */
    long countByUserIdAndStatus(Long userId, JobStatus status);

    /**
     * Checks if a job with the given ID belongs to the given user.
     * Faster than findByIdAndUserId when you only need a yes/no answer.
     *
     * <p>Generated SQL:
     * {@code SELECT COUNT(*) > 0 FROM jobs WHERE id = ? AND user_id = ?}
     */
    boolean existsByIdAndUserId(Long id, Long userId);

    // ==============================================================
    // 2. JPQL @Query — when method name derivation gets too complex
    //    JPQL uses ENTITY and FIELD names, not table/column names.
    //    'j.user.id' navigates the @ManyToOne relationship.
    // ==============================================================

    /**
     * Retrieves jobs filtered by status for a user.
     * Demonstrates JPQL with named parameters (@Param).
     *
     * <p>JPQL: Uses entity class "Job" (not table "jobs") and field "user.id"
     * (not column "user_id") — this is the key difference from native SQL.
     *
     * @param userId the user's ID
     * @param status the status filter
     * @return filtered list of jobs
     */
    @Query("SELECT j FROM Job j WHERE j.user.id = :userId AND j.status = :status " +
           "ORDER BY j.appliedDate DESC")
    List<Job> findByUserIdAndStatus(
        @Param("userId") Long userId,
        @Param("status") JobStatus status
    );

    /**
     * Updates only the AI feedback field of a job — avoids loading the entire
     * entity and triggering unnecessary UPDATE for all columns.
     *
     * <p>{@code @Modifying} is REQUIRED for any @Query that is INSERT/UPDATE/DELETE.
     * Without it, Spring throws an exception.
     * {@code clearAutomatically = true} clears the JPA first-level cache after
     * the update, so subsequent findById calls see the new value.
     *
     * @param jobId      the job to update
     * @param aiFeedback the Claude API response string
     */
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Job j SET j.aiFeedback = :aiFeedback WHERE j.id = :jobId")
    void updateAiFeedback(
        @Param("jobId")      Long jobId,
        @Param("aiFeedback") String aiFeedback
    );

    // ==============================================================
    // 3. NATIVE @Query — raw SQL for DB-specific or complex aggregations
    //    nativeQuery = true tells Spring to send SQL directly to MySQL.
    //    Use this when JPQL can't express what you need.
    // ==============================================================

    /**
     * Dashboard statistics: counts jobs per status for a user in a SINGLE query.
     * This is more efficient than making 4 separate countByStatus() calls.
     *
     * <p>Returns a List of Object[] where each row is [status_string, count].
     * The Service layer converts this to a Map<String, Long>.
     *
     * <p>Native SQL chosen here because GROUP BY with ENUM is cleaner in raw SQL.
     *
     * @param userId the user's ID
     * @return list of [status, count] pairs
     */
    @Query(
        value  = "SELECT status, COUNT(*) as count FROM jobs WHERE user_id = :userId GROUP BY status",
        nativeQuery = true
    )
    List<Object[]> countJobsByStatusForUser(@Param("userId") Long userId);

    /**
     * Searches jobs by company or role name (case-insensitive).
     * Uses MySQL LIKE operator — not easily expressible with query derivation.
     *
     * <p>Native SQL with LOWER() for case-insensitive search across two columns.
     *
     * @param userId  the user's ID
     * @param keyword the search term
     * @return matching jobs
     */
    @Query(
        value = "SELECT * FROM jobs WHERE user_id = :userId " +
                "AND (LOWER(company) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
                "  OR LOWER(role) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                "ORDER BY applied_date DESC",
        nativeQuery = true
    )
    List<Job> searchJobsByKeyword(
        @Param("userId")  Long userId,
        @Param("keyword") String keyword
    );
}
