package com.sanhith.jobtracker.service;

import com.sanhith.jobtracker.dto.AuthResponse;
import com.sanhith.jobtracker.dto.RegisterRequest;
import com.sanhith.jobtracker.entity.User;
import com.sanhith.jobtracker.exception.DuplicateResourceException;
import com.sanhith.jobtracker.exception.ResourceNotFoundException;
import com.sanhith.jobtracker.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * UserService — Business logic for user registration and lookup.
 *
 * <p>OOP Principles Applied:
 * <ul>
 *   <li><strong>Single Responsibility</strong>: Only handles user-related operations.
 *       JWT generation lives in JwtService. Password encoding uses Spring's PasswordEncoder.</li>
 *   <li><strong>Dependency Injection</strong>: Dependencies are injected via constructor
 *       (not field injection with @Autowired). Constructor injection is preferred because:
 *       - It makes dependencies explicit and visible
 *       - It makes the class easier to unit test (just pass mocks)
 *       - It allows fields to be final (immutable after construction)</li>
 * </ul>
 *
 * <p>{@code @Transactional} on write methods: if any step in the method fails,
 * the entire database transaction is rolled back. Prevents partial data corruption.
 *
 * @author Sanhith
 */
@Service
@Transactional(readOnly = true) // Default: all methods are read-only transactions
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    // Constructor injection — dependencies are final (immutable)
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository  = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Registers a new user account.
     *
     * <p>Steps:
     * <ol>
     *   <li>Check username uniqueness (fail fast — before any DB write)</li>
     *   <li>Check email uniqueness</li>
     *   <li>Hash the raw password with BCrypt</li>
     *   <li>Save the User entity</li>
     * </ol>
     *
     * <p>The raw password string is immediately discarded after hashing.
     * It is NEVER stored, logged, or returned.
     *
     * @param request the registration data from the frontend
     * @return the saved User entity (used by AuthController to build JWT response)
     * @throws DuplicateResourceException if username or email already exists
     */
    @Transactional // Overrides class-level readOnly=true for this write operation
    public User registerUser(RegisterRequest request) {
        log.info("Attempting to register new user with username: {}", request.getUsername());

        // Step 1: Fail fast — check uniqueness BEFORE attempting INSERT
        if (userRepository.existsByUsername(request.getUsername())) {
            log.error("Registration failed: username '{}' is already taken", request.getUsername());
            throw DuplicateResourceException.forUsername(request.getUsername());
        }

        if (userRepository.existsByEmail(request.getEmail())) {
            log.error("Registration failed: email '{}' is already registered", request.getEmail());
            throw DuplicateResourceException.forEmail(request.getEmail());
        }

        // Step 2: Build the User entity using Lombok's builder pattern
        User newUser = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                // BCrypt hash — raw password is never persisted
                .password(passwordEncoder.encode(request.getPassword()))
                .role("USER")
                .build();

        User savedUser = userRepository.save(newUser);
        log.info("Successfully registered user with id: {}", savedUser.getId());
        return savedUser;
    }

    /**
     * Loads a user by username — used by Spring Security's UserDetailsService
     * during JWT authentication and login validation.
     *
     * @param username the username to look up
     * @return the User entity
     * @throws ResourceNotFoundException if no user exists with this username
     */
    public User findByUsername(String username) {
        log.info("Looking up user by username: {}", username);
        return userRepository.findByUsername(username)
                .orElseThrow(() -> ResourceNotFoundException.forUser(username));
    }

    /**
     * Loads a user by ID — used for internal lookups (e.g., job ownership checks).
     *
     * @param userId the user's primary key
     * @return the User entity
     * @throws ResourceNotFoundException if no user exists with this ID
     */
    public User findById(Long userId) {
        log.info("Looking up user by id: {}", userId);
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
    }
}
