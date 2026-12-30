
package com.brewops.backend.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.CreateUserRequest;
import com.brewops.backend.dto.LoginRequest;
import com.brewops.backend.dto.LoginResponse;
import com.brewops.backend.dto.RegisterRequest;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.Role;
import com.brewops.backend.entity.User;
import com.brewops.backend.exception.DuplicateEmailException;
import com.brewops.backend.exception.ResourceNotFoundException;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.RoleRepository;
import com.brewops.backend.repository.UserRepository;
import com.brewops.backend.security.JwtService;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final BranchRepository branchRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            BranchRepository branchRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.branchRepository = branchRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    private String normalizeEmail(String email) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email cannot be empty");
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }

    // Customer Registration
    @Transactional
    public User registerUser(RegisterRequest request) {

        String email = normalizeEmail(request.getEmail());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateEmailException("Email already registered");
        }

        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new RuntimeException("CUSTOMER role not found"));

        User user = new User();

        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(customerRole);
        user.setTokenVersion(0L);
        user.setActive(true);

        return userRepository.save(user);
    }

    // User Login
    @Transactional(readOnly = true)
    public LoginResponse loginUser(LoginRequest request) {

        String email = normalizeEmail(request.getEmail());

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BadCredentialsException(
                        "Invalid email or password"));

        if (!user.isActive()) {
            throw new BadCredentialsException("Invalid email or password");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password");
        }

        String token = jwtService.generateToken(
                user.getEmail(),
                user.getRole().getName(),
                user.getTokenVersion());

        return new LoginResponse(
                token,
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().getName());
    }

    // Create users with assigned roles and branches
    @Transactional
    public User createUserWithRole(CreateUserRequest request) {

        String email = normalizeEmail(request.getEmail());

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateEmailException("Email already registered");
        }

        if (request.getRole() == null || request.getRole().isBlank()) {
            throw new IllegalArgumentException("Role is required");
        }

        String roleName = request.getRole().trim().toUpperCase(Locale.ROOT);

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid role: " + roleName));

        User user = new User();

        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setTokenVersion(0L);
        user.setActive(true);

        // Branch assignment for branch-specific employees
        if ("BRANCH_MANAGER".equals(roleName) || "STAFF".equals(roleName)) {

            if (request.getBranchId() == null) {
                throw new IllegalArgumentException(
                        "Branch ID is required for " + roleName);
            }

            Branch branch = branchRepository.findById(request.getBranchId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Branch not found with ID: " + request.getBranchId()));

            if (!branch.isActive()) {
                throw new IllegalArgumentException(
                        "Cannot assign user to an inactive branch");
            }

            user.setBranch(branch);

        } else {

            if (request.getBranchId() != null) {
                throw new IllegalArgumentException(
                        "Branch assignment is not allowed for role: " + roleName);
            }
        }

        return userRepository.save(user);
    }

    // Get all users
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(user -> {
                    Map<String, Object> details = new java.util.HashMap<>();

                    details.put("id", user.getId());
                    details.put("name", user.getName());
                    details.put("email", user.getEmail());
                    details.put("role", user.getRole().getName());
                    details.put("active", user.isActive());

                    if (user.getBranch() != null) {
                        details.put("branchId", user.getBranch().getId());
                        details.put("branchName", user.getBranch().getBranchName());
                    } else {
                        details.put("branchId", null);
                        details.put("branchName", null);
                    }

                    return details;
                })
                .toList();
    }

    // Revoke all existing tokens
    @Transactional
    public void revokeUserTokens(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);
    }

    // Deactivate account and revoke existing tokens
    @Transactional
    public void deactivateUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!user.isActive()) {
            throw new IllegalArgumentException("User account is already inactive");
        }

        user.setActive(false);
        user.setTokenVersion(user.getTokenVersion() + 1);

        userRepository.save(user);
    }

    // Reactivate account
    @Transactional
    public void reactivateUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.isActive()) {
            throw new IllegalArgumentException("User account is already active");
        }

        user.setActive(true);
        user.setTokenVersion(user.getTokenVersion() + 1);

        userRepository.save(user);
    }

    // Reset user password and revoke existing tokens
    @Transactional
    public void resetUserPassword(Long userId, String newPassword) {

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        if (newPassword == null || newPassword.length() < 8
                || newPassword.length() > 72) {
            throw new IllegalArgumentException(
                    "Password must contain between 8 and 72 characters");
        }

        user.setPassword(passwordEncoder.encode(newPassword));

        // Revoke all existing JWT tokens
        user.setTokenVersion(user.getTokenVersion() + 1);

        userRepository.save(user);
    }

}
