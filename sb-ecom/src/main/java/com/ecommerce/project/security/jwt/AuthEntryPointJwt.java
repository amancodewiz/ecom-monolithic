package com.ecommerce.project.security.jwt;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * AuthEntryPointJwt
 *
 * Purpose:
 *  - This class customizes the response returned when a client tries to access a
 *    protected endpoint WITHOUT being authenticated (or with invalid auth).
 *  - Instead of an HTML error page (not useful for APIs), we return a clean JSON payload
 *    with HTTP 401 Unauthorized and some helpful fields (status, error, message, path).
 *
 * When it runs:
 *  - Spring Security invokes AuthenticationEntryPoint#commence(...) whenever an
 *    AuthenticationException occurs BEFORE an Authentication has been established.
 *  - Typical cases: missing/invalid JWT, no credentials, expired token, etc.
 */
@Component // Make this a Spring bean so it can be injected into SecurityConfig
public class AuthEntryPointJwt implements AuthenticationEntryPoint {

    private static final Logger log = LoggerFactory.getLogger(AuthEntryPointJwt.class);

    /**
     * Called by Spring Security whenever an unauthenticated request hits a protected resource.
     *
     * @param request  current HTTP request (used to include request path in the error body)
     * @param response current HTTP response (we write our JSON error here)
     * @param authException the authentication error that triggered this entry point
     */
    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {

        // Log the reason—useful in server logs for debugging/monitoring
        log.error("Unauthorized error: {}", authException.getMessage());

        // We’re building a JSON error response (not HTML)
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED); // 401
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        // Minimal, consistent error body for clients (frontend, Postman, other services)
        Map<String, Object> body = new HashMap<>();
        body.put("status", HttpServletResponse.SC_UNAUTHORIZED);
        body.put("error", "Unauthorized");
        // Keep the exception message concise; avoid leaking sensitive details in production
        body.put("message", authException.getMessage());
        // Include the path so clients know which endpoint failed
        body.put("path", request.getServletPath());

        // Serialize the map as JSON to the response output stream
        new ObjectMapper().writeValue(response.getOutputStream(), body);
    }
}
