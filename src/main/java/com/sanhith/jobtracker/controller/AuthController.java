package com.sanhith.jobtracker.controller;

import com.sanhith.jobtracker.dto.AuthResponse;
import com.sanhith.jobtracker.dto.LoginRequest;
import com.sanhith.jobtracker.dto.RegisterRequest;
import com.sanhith.jobtracker.entity.User;
import com.sanhith.jobtracker.service.JwtService;
import com.sanhith.jobtracker.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

/**
 * AuthController — Handles user registration and login.
 * Exposes public endpoints (no JWT required).
 *
 * <p>REST API:
 * <pre>
 * POST /api/auth/register  → registers new user, returns JWT
 * POST /api/auth/login     → authenticates user, returns JWT
 * </pre>
 *
 * <p>Design Rules (Spring MVC Best Practices):
 * <ul>
 *   <li>Controllers are THIN — no business logic here, only HTTP in/out</li>
 *   <li>{@code @Valid} triggers Bean Validation on the request body BEFORE the method runs</li>
 *   <li>{@code ResponseEntity<T>} gives full control over HTTP status codes</li>
 *   <li>All actual work is delegated to the Service layer</li>
 * </ul>
 *
 * @author Sanhith
 */
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*") // Allow frontend dev server to call this API
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final UserService         userService;
    private final JwtService          jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthController(UserService userService,
                          JwtService jwtService,
                          AuthenticationManager authenticationManager) {
        this.userService          = userService;
        this.jwtService           = jwtService;
        this.authenticationManager = authenticationManager;
    }

    /**
     * POST /api/auth/register
     *
     * <p>Registers a new user and immediately returns a JWT token,
     * so the user is logged in right after registration (no extra login step).
     *
     * @param request validated registration data (@Valid ensures constraints are met)
     * @return 201 Created with AuthResponse containing JWT token
     */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        log.info("Registration request received for username: {}", request.getUsername());

        // Delegate to service — controller does NOT know about BCrypt, DB, etc.
        User savedUser = userService.registerUser(request);

        // Generate JWT for the newly registered user
        String token = jwtService.generateToken(savedUser.getUsername());

        AuthResponse response = new AuthResponse(
                token,
                savedUser.getUsername(),
                savedUser.getRole(),
                savedUser.getId()
        );

        log.info("Registration successful for username: {}", request.getUsername());
        // 201 Created — semantically correct for a resource creation endpoint
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * POST /api/auth/login
     *
     * <p>Authenticates the user using Spring Security's AuthenticationManager,
     * which internally calls UserDetailsService → loads user → checks BCrypt hash.
     * If authentication fails, Spring throws BadCredentialsException,
     * which GlobalExceptionHandler converts to a 401 response.
     *
     * @param request validated login credentials
     * @return 200 OK with AuthResponse containing JWT token
     */
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("Login request received for username: {}", request.getUsername());

        // Spring Security validates username + password. Throws BadCredentialsException if invalid.
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(),
                        request.getPassword()
                )
        );

        // Authentication succeeded — generate JWT
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        String token = jwtService.generateToken(userDetails.getUsername());

        // Load the full user to include userId in response
        User user = userService.findByUsername(userDetails.getUsername());

        AuthResponse response = new AuthResponse(
                token,
                user.getUsername(),
                user.getRole(),
                user.getId()
        );

        log.info("Login successful for username: {}", request.getUsername());
        return ResponseEntity.ok(response);
    }
}
