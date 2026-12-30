
package com.brewops.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.BranchRequest;
import com.brewops.backend.dto.BranchResponse;
import com.brewops.backend.service.BranchService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/branches")
@Validated
public class BranchController {

    private final BranchService branchService;

    public BranchController(BranchService branchService) {
        this.branchService = branchService;
    }

    // 1. Create a new branch
    // SUPER_ADMIN only
    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BranchResponse> createBranch(
            @Valid @RequestBody BranchRequest request) {

        BranchResponse response =
                branchService.createBranch(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Get all branches
    // SUPER_ADMIN only
    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<BranchResponse>> getAllBranches() {

        return ResponseEntity.ok(
                branchService.getAllBranches()
        );
    }

    // 3. Get only active branches
    // SUPER_ADMIN and CUSTOMER
    @GetMapping("/active")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN', 'CUSTOMER')")
    public ResponseEntity<List<BranchResponse>> getActiveBranches() {

        return ResponseEntity.ok(
                branchService.getActiveBranches()
        );
    }

    // 4. Get branch by ID
    // SUPER_ADMIN only
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BranchResponse> getBranchById(
            @PathVariable
            @Positive(message = "Branch ID must be positive")
            Long id) {

        return ResponseEntity.ok(
                branchService.getBranchById(id)
        );
    }

    // 5. Update branch
    // SUPER_ADMIN only
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BranchResponse> updateBranch(
            @PathVariable
            @Positive(message = "Branch ID must be positive")
            Long id,
            @Valid @RequestBody BranchRequest request) {

        return ResponseEntity.ok(
                branchService.updateBranch(id, request)
        );
    }

    // 6. Soft delete branch
    // SUPER_ADMIN only
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<String> deleteBranch(
            @PathVariable
            @Positive(message = "Branch ID must be positive")
            Long id) {

        String message = branchService.deleteBranch(id);

        return ResponseEntity.ok(message);
    }

    // 7. Activate branch
    // SUPER_ADMIN only
    @PutMapping("/{id}/activate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BranchResponse> activateBranch(
            @PathVariable
            @Positive(message = "Branch ID must be positive")
            Long id) {

        return ResponseEntity.ok(
                branchService.activateBranch(id)
        );
    }
}
