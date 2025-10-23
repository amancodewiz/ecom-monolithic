package com.ecommerce.project.controller;

import com.ecommerce.project.model.AppRole;
import com.ecommerce.project.model.Role;
import com.ecommerce.project.model.User;                     // ✅ Domain model class for User
import com.ecommerce.project.repositories.RoleRepository;   // ✅ Role repository interface
import com.ecommerce.project.repositories.UserRepository;   // ✅ User repository interface
import com.ecommerce.project.security.jwt.JwtUtils;
import com.ecommerce.project.security.request.LoginRequest;
import com.ecommerce.project.security.request.SignupRequest;
import com.ecommerce.project.security.response.UserInfoResponse;
import com.ecommerce.project.security.services.UserDetailsImpl;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * AuthController handles all authentication and registration-related endpoints.
 *
 * Responsibilities:
 *  - User sign-in (authenticate and generate JWT)
 *  - User sign-up (register a new account and assign roles)
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder encoder;

    @Autowired
    private JwtUtils jwtUtils;

    /**
     * ============================
     * USER LOGIN ENDPOINT (/signin)
     * ============================
     *
     * Authenticates a user using username and password,
     * then generates a JWT token for subsequent requests.
     */
    @PostMapping("/signin")
    public ResponseEntity<?> authenticateUser(@RequestBody LoginRequest loginRequest) {
        try {
            // Authenticate using username and password
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            loginRequest.getUsername(), loginRequest.getPassword()
                    )
            );

            // Store authentication details in the security context for this session
            SecurityContextHolder.getContext().setAuthentication(authentication);

            // Retrieve authenticated user details
            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

            // Generate a JWT token for this user
            ResponseCookie jwtCookie = jwtUtils.generateJwtCookie(userDetails);

            // Extract user roles
            List<String> roles = userDetails.getAuthorities()
                    .stream()
                    .map(a -> a.getAuthority())
                    .toList();

            // Return JWT token + basic user info in response
            UserInfoResponse response = new UserInfoResponse(userDetails.getId(), userDetails.getUsername(), roles);

            return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE,
                            jwtCookie.toString())
                    .body(response);


        } catch (AuthenticationException ex) {
            // Return 401 Unauthorized for invalid credentials
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid username or password", "status", false));
        }
    }

    /**
     * ==============================
     * USER REGISTRATION (/signup)
     * ==============================
     *
     * Registers a new user by:
     *  - Validating username/email uniqueness
     *  - Encoding the password securely
     *  - Assigning appropriate roles (default = ROLE_USER)
     *  - Saving to the database
     */
    @PostMapping("/signup")
    public ResponseEntity<?> registerUser(@Valid @RequestBody SignupRequest signupRequest) {

        // ✅ 1. Check for duplicate username
        if (userRepository.existsByUsername(signupRequest.getUsername())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Username is already in use"));
        }

        // ✅ 2. Check for duplicate email
        if (userRepository.existsByEmail(signupRequest.getEmail())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email is already in use"));
        }

        // ✅ 3. Create a new User entity (encode password before saving)
        User user = new User(
                signupRequest.getUsername(),
                signupRequest.getEmail(),
                encoder.encode(signupRequest.getPassword()) // Password is encrypted using BCrypt
        );

        // ✅ 4. Get roles from the request (can be null)
        Set<String> strRoles = signupRequest.getRoles();
        Set<Role> roles = new HashSet<>();

        // ✅ 5. Assign default role if none is provided
        if (strRoles == null || strRoles.isEmpty()) {
            Role userRole = roleRepository.findByRoleName(AppRole.ROLE_USER)
                    .orElseThrow(() -> new RuntimeException("Error: Default role not found"));
            roles.add(userRole);
        } else {
            // ✅ 6. Convert input strings ("admin", "seller") → Role entities
            strRoles.forEach(r -> {
                String role = r == null ? "" : r.toLowerCase(Locale.ROOT);
                switch (role) {
                    case "admin" -> {
                        Role adminRole = roleRepository.findByRoleName(AppRole.ROLE_ADMIN)
                                .orElseThrow(() -> new RuntimeException("Error: Admin role not found"));
                        roles.add(adminRole);
                    }
                    case "seller" -> {
                        Role sellerRole = roleRepository.findByRoleName(AppRole.ROLE_SELLER)
                                .orElseThrow(() -> new RuntimeException("Error: Seller role not found"));
                        roles.add(sellerRole);
                    }
                    default -> {
                        Role userRole = roleRepository.findByRoleName(AppRole.ROLE_USER)
                                .orElseThrow(() -> new RuntimeException("Error: User role not found"));
                        roles.add(userRole);
                    }
                }
            });
        }

        // ✅ 7. Assign roles to user
        user.setRoles(roles);

        // ✅ 8. Save user to database
        userRepository.save(user);

        // ✅ 9. Return success message
        return ResponseEntity.ok(Map.of("message", "User registered successfully"));
    }

    @GetMapping("/username")
    public String currentUserName(Authentication authentication) {
        if(authentication == null)
            return authentication.getName();
        else
            return "NULL";

    }

    @GetMapping("/user")
    public String ge(Authentication authentication) {
        if(authentication == null)
            return authentication.getName();
        else
            return "NULL";

    }
}
