package com.sanhith.jobtracker.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * DuplicateResourceException — thrown when trying to create a resource
 * that already exists (e.g., registering with an existing username/email).
 *
 * <p>Maps to HTTP 409 Conflict — the correct status when the request
 * conflicts with the current state of the server.
 *
 * @author Sanhith
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }

    // Convenience factory methods
    public static DuplicateResourceException forUsername(String username) {
        return new DuplicateResourceException("Username '" + username + "' is already taken");
    }

    public static DuplicateResourceException forEmail(String email) {
        return new DuplicateResourceException("An account with email '" + email + "' already exists");
    }
}
