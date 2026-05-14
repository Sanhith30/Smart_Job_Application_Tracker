package com.sanhith.jobtracker.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * AuthResponse — DTO returned by both login and register endpoints.
 *
 * <p>Contains the JWT token the frontend must include in the
 * Authorization header for all subsequent API calls:
 * {@code Authorization: Bearer <token>}
 *
 * @author Sanhith
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String token;
    @Builder.Default
    private String tokenType = "Bearer";
    private String username;
    private String role;
    private Long userId;

    // Convenience constructor for the service layer
    public AuthResponse(String token, String username, String role, Long userId) {
        this.token     = token;
        this.tokenType = "Bearer";
        this.username  = username;
        this.role      = role;
        this.userId    = userId;
    }
}
