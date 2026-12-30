
package com.brewops.backend.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.CreateUserRequest;
import com.brewops.backend.dto.ResetPasswordRequest;
import com.brewops.backend.entity.User;
import com.brewops.backend.service.UserService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // 1. Create user - SUPER_ADMIN only
    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> createUser(
            @Valid @RequestBody CreateUserRequest request) {

        User user = userService.createUserWithRole(request);

        Map<String, Object> response = Map.of(
                "id", user.getId(),
                "name", user.getName(),
                "email", user.getEmail(),
                "role", user.getRole().getName(),
                "active", user.isActive(),
                "message", "User created successfully"
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Get all users - SUPER_ADMIN only
    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<Map<String, Object>>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    // 3. Revoke all existing tokens - SUPER_ADMIN only
    @PutMapping("/{userId}/revoke-tokens")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> revokeUserTokens(
            @PathVariable @Positive Long userId) {

        userService.revokeUserTokens(userId);

        return ResponseEntity.ok(
                Map.of(
                        "userId", userId,
                        "message", "All existing user tokens have been revoked"
                )
        );
    }

    // 4. Deactivate user account - SUPER_ADMIN only
    @PutMapping("/{userId}/deactivate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> deactivateUser(
            @PathVariable @Positive Long userId) {

        userService.deactivateUser(userId);

        return ResponseEntity.ok(
                Map.of(
                        "userId", userId,
                        "active", false,
                        "message", "User account deactivated successfully"
                )
        );
    }

    // 5. Reactivate user account - SUPER_ADMIN only
    @PutMapping("/{userId}/reactivate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> reactivateUser(
            @PathVariable @Positive Long userId) {

        userService.reactivateUser(userId);

        return ResponseEntity.ok(
                Map.of(
                        "userId", userId,
                        "active", true,
                        "message", "User account reactivated successfully"
                )
        );
    }

    // 6. Reset user password - SUPER_ADMIN only
    @PutMapping("/{userId}/reset-password")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<String> resetPassword(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody ResetPasswordRequest request) {

        userService.resetUserPassword(
                userId,
                request.getNewPassword()
        );

        return ResponseEntity.ok(
                "User password reset successfully"
        );
    }
}
