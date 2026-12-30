
package com.brewops.backend.controller;

import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.LoginRequest;
import com.brewops.backend.dto.LoginResponse;
import com.brewops.backend.dto.RegisterRequest;
import com.brewops.backend.dto.RegisterResponse;
import com.brewops.backend.entity.User;
import com.brewops.backend.security.LoginRateLimitService;
import com.brewops.backend.service.UserService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final LoginRateLimitService loginRateLimitService;

    public AuthController(
            UserService userService,
            LoginRateLimitService loginRateLimitService) {

        this.userService = userService;
        this.loginRateLimitService = loginRateLimitService;
    }

    // Registration API
    @PostMapping("/register")
    public ResponseEntity<RegisterResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        User user = userService.registerUser(request);

        RegisterResponse response = new RegisterResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().getName(),
                "Registration successful"
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Login API with failed-attempt rate limiting
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        String clientIp = httpRequest.getRemoteAddr();

        String rateLimitKey = clientIp + ":" + email;

        // Check whether login attempts are allowed
        if (!loginRateLimitService.isAllowed(rateLimitKey)) {

            return ResponseEntity
                    .status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of(
                            "error", "Too many login attempts",
                            "message", "Please try again after 15 minutes"
                    ));
        }

        try {

            // Authenticate user
            LoginResponse response = userService.loginUser(request);

            // Reset failed attempts after successful login
            loginRateLimitService.reset(rateLimitKey);

            return ResponseEntity.ok(response);

        } catch (BadCredentialsException exception) {

            // Record only failed authentication attempts
            loginRateLimitService.recordFailure(rateLimitKey);

            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error", "Invalid email or password"
                    ));
        }
    }
}
