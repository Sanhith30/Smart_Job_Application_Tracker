package com.sanhith.jobtracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * LoginRequest — DTO for POST /api/auth/login.
 *
 * <p>Accepts username + password from the frontend login form.
 * If valid, the AuthController returns a JWT token in LoginResponse.
 *
 * @author Sanhith
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;
}
