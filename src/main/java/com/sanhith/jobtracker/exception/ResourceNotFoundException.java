package com.sanhith.jobtracker.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * ResourceNotFoundException — thrown when a requested entity does not exist.
 *
 * <p>Examples:
 * <ul>
 *   <li>GET /api/jobs/999 where job 999 does not exist</li>
 *   <li>User lookup during JWT validation for a deleted account</li>
 * </ul>
 *
 * <p>Extends {@link RuntimeException} (unchecked) so it doesn't need
 * to be declared in method signatures — cleaner service layer code.
 *
 * <p>{@code @ResponseStatus} is a hint; the actual HTTP status is set
 * by GlobalExceptionHandler for full control over the response body.
 *
 * @author Sanhith
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    // Convenience factory methods for common use cases
    public static ResourceNotFoundException forJob(Long jobId) {
        return new ResourceNotFoundException("Job not found with id: " + jobId);
    }

    public static ResourceNotFoundException forUser(String username) {
        return new ResourceNotFoundException("User not found with username: " + username);
    }
}
