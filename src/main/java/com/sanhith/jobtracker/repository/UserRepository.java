package com.sanhith.jobtracker.repository;

import com.sanhith.jobtracker.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * UserRepository — Spring Data JPA Repository for the {@link User} entity.
 *
 * <p>By extending {@link JpaRepository}, we get the following CRUD methods
 * for FREE — no implementation class needed:
 * <ul>
 *   <li>{@code save(User)}           — INSERT or UPDATE</li>
 *   <li>{@code findById(Long)}       — SELECT WHERE id = ?</li>
 *   <li>{@code findAll()}            — SELECT * FROM users</li>
 *   <li>{@code deleteById(Long)}     — DELETE WHERE id = ?</li>
 *   <li>{@code existsById(Long)}     — SELECT COUNT(*) WHERE id = ?</li>
 *   <li>{@code count()}              — SELECT COUNT(*)</li>
 * </ul>
 *
 * <p>Custom query methods below use Spring Data JPA's
 * <strong>Query Derivation</strong> feature: the method name IS the query.
 * Spring parses "findByUsername" → generates "SELECT * FROM users WHERE username = ?"
 * automatically. No SQL or @Query annotation needed for simple lookups.
 *
 * <p>OOP Principle: <strong>Interface Segregation</strong> — UserRepository
 * only declares methods relevant to User lookup. Job-specific queries
 * live in JobRepository, not here.
 *
 * @author Sanhith
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Finds a user by their username (used during JWT authentication).
     *
     * <p>Generated SQL: {@code SELECT * FROM users WHERE username = ?}
     *
     * @param username the unique username to look up
     * @return an Optional containing the User if found, or empty if not found.
     *         Using Optional forces the caller to handle the "not found" case
     *         explicitly — no NullPointerExceptions.
     */
    Optional<User> findByUsername(String username);

    /**
     * Finds a user by their email address (used during registration uniqueness check).
     *
     * <p>Generated SQL: {@code SELECT * FROM users WHERE email = ?}
     *
     * @param email the email address to look up
     * @return Optional<User>
     */
    Optional<User> findByEmail(String email);

    /**
     * Checks if a username already exists (used in registration to give a
     * meaningful error before attempting an INSERT that would fail).
     *
     * <p>Generated SQL: {@code SELECT COUNT(*) > 0 FROM users WHERE username = ?}
     *
     * @param username the username to check
     * @return true if a user with this username exists, false otherwise
     */
    boolean existsByUsername(String username);

    /**
     * Checks if an email already exists (prevents duplicate account registrations).
     *
     * <p>Generated SQL: {@code SELECT COUNT(*) > 0 FROM users WHERE email = ?}
     *
     * @param email the email to check
     * @return true if an account with this email already exists
     */
    boolean existsByEmail(String email);
}
