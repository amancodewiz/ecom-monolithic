package com.ecommerce.project.security.jwt;

import com.ecommerce.project.security.services.UserDetailsServiceImpl;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * AuthTokenFilter is a custom Spring Security filter.
 *
 * It extends OncePerRequestFilter, meaning:
 *  - It runs exactly once for every request.
 *  - It is ideal for filters like JWT authentication.
 *
 * Responsibility:
 *  1. Extract JWT token from the Authorization header.
 *  2. Validate the token using JwtUtils.
 *  3. Retrieve user details from the database.
 *  4. Set the Authentication object into the SecurityContext.
 *
 * Once this filter succeeds, Spring Security will treat the user as authenticated.
 */
@Component
public class AuthTokenFilter extends OncePerRequestFilter {

    // Utility class for generating, validating, and parsing JWT tokens
    @Autowired
    private JwtUtils jwtUtils;

    // Custom service that loads user details (username, roles, etc.) from DB
    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    // Logger for debugging and error tracking
    private static final Logger logger = LoggerFactory.getLogger(AuthTokenFilter.class);

    /**
     * Core filter logic.
     * This method executes for every HTTP request before it reaches the controller.
     *
     * @param request  the incoming HTTP request
     * @param response the outgoing HTTP response
     * @param filterChain the rest of the filters in the chain
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        // Log the request URI for debugging purposes
        logger.debug("AuthTokenFilter called for URI: {}", request.getRequestURI());

        try {
            // 1️⃣ Extract the JWT token from the "Authorization" header
            String jwt = parseJwt(request);

            // 2️⃣ Validate the JWT and set authentication if valid
            if (jwt != null && jwtUtils.validateJwtToken(jwt)) {

                // Extract the username from the token payload
                String username = jwtUtils.getUserNameFromJwtToken(jwt);

                // Load the full user details (authorities, password hash, etc.) from the DB
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                // 3️⃣ Create an Authentication object representing the logged-in user
                // - Principal: userDetails (who the user is)
                // - Credentials: null (we don’t need password here)
                // - Authorities: list of roles (e.g. ROLE_USER, ROLE_ADMIN)
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );

                logger.debug("Roles from JWT: {}", userDetails.getAuthorities());

                // Attach additional web request details (e.g., remote IP, session ID)
                authentication.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request)
                );

                // 4️⃣ Store the Authentication object inside the SecurityContext
                // This tells Spring Security that the user is authenticated
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }

        } catch (Exception e) {
            // If anything fails (invalid token, expired, malformed, etc.), log the error.
            // The request will continue, but without authentication (Spring will reject later).
            logger.error("Cannot set user authentication: {}", e);
        }

        // 5️⃣ Continue with the filter chain
        // This ensures the request proceeds to the next filter / controller.
        filterChain.doFilter(request, response);
    }

    /**
     * Helper method to extract the JWT token from the Authorization header.
     *
     * Typical header format:
     *     Authorization: Bearer <token>
     *
     * @param request incoming HTTP request
     * @return the JWT string, or null if not found or invalid format
     */
    private String parseJwt(HttpServletRequest request) {
        // Delegate the actual header extraction logic to JwtUtils
        String jwt = jwtUtils.getJwtFromCookies(request);
        logger.debug("JWT extracted in AuthTokenFilter: {}", jwt);
        return jwt;
    }
}
