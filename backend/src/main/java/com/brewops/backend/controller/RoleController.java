
package com.brewops.backend.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/roles")
public class RoleController {

    @GetMapping("/admin")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public Map<String, String> adminAccess() {
        return Map.of(
                "message", "Welcome Super Admin!",
                "role", "SUPER_ADMIN"
        );
    }

    @GetMapping("/manager")
    @PreAuthorize("hasRole('BRANCH_MANAGER')")
    public Map<String, String> managerAccess() {
        return Map.of(
                "message", "Welcome Branch Manager!",
                "role", "BRANCH_MANAGER"
        );
    }

    @GetMapping("/staff")
    @PreAuthorize("hasRole('STAFF')")
    public Map<String, String> staffAccess() {
        return Map.of(
                "message", "Welcome Staff!",
                "role", "STAFF"
        );
    }

    @GetMapping("/analyst")
    @PreAuthorize("hasRole('BUSINESS_ANALYST')")
    public Map<String, String> analystAccess() {
        return Map.of(
                "message", "Welcome Business Analyst!",
                "role", "BUSINESS_ANALYST"
        );
    }

    @GetMapping("/customer")
    @PreAuthorize("hasRole('CUSTOMER')")
    public Map<String, String> customerAccess() {
        return Map.of(
                "message", "Welcome Customer!",
                "role", "CUSTOMER"
        );
    }
}
