package com.sanhith.jobtracker.config;

import com.sanhith.jobtracker.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JwtAuthFilter — Intercepts every HTTP request to check for a valid JWT token.
 *
 * <p>Extends {@link OncePerRequestFilter} to guarantee a single execution per request.
 *
 * <p>Workflow:
 * <ol>
 *   <li>Check if the "Authorization" header exists and starts with "Bearer ".</li>
 *   <li>If yes, extract the token and parse the username.</li>
 *   <li>If username exists and the user isn't already authenticated in the context:</li>
 *   <li>Load the user from DB (via UserDetailsService).</li>
 *   <li>Validate the token against the user.</li>
 *   <li>If valid, create an Authentication token and place it in the SecurityContext.</li>
 * </ol>
 *
 * <p>After this filter runs, the {@code @AuthenticationPrincipal} annotation in
 * controllers will have access to the authenticated user.
 *
 * @author Sanhith
 */
import com.sanhith.jobtracker.service.UserService;

// ... (imports remain the same above, except we need org.springframework.security.core.userdetails.User)

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserService userService;

    public JwtAuthFilter(JwtService jwtService, UserService userService) {
        this.jwtService = jwtService;
        this.userService = userService;
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String username;

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        jwt = authHeader.substring(7);

        try {
            username = jwtService.extractUsername(jwt);

            if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                // Load user from database using UserService directly (breaks circular dependency)
                com.sanhith.jobtracker.entity.User dbUser = userService.findByUsername(username);
                UserDetails userDetails = org.springframework.security.core.userdetails.User.builder()
                        .username(dbUser.getUsername())
                        .password(dbUser.getPassword())
                        .roles(dbUser.getRole())
                        .build();

                if (jwtService.isTokenValid(jwt, userDetails)) {
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userDetails,
                            null, 
                            userDetails.getAuthorities()
                    );
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception ex) {
            logger.error("Failed to parse JWT token: " + ex.getMessage());
        }

        filterChain.doFilter(request, response);
    }
}
