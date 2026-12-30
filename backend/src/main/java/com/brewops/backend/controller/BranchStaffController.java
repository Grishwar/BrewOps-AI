
package com.brewops.backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.brewops.backend.dto.AssignStaffRequest;
import com.brewops.backend.dto.BranchStaffResponse;
import com.brewops.backend.service.BranchStaffService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

@RestController
@RequestMapping("/api/branch-staff")
@Validated
public class BranchStaffController {

    private final BranchStaffService branchStaffService;

    public BranchStaffController(
            BranchStaffService branchStaffService) {

        this.branchStaffService = branchStaffService;
    }

    // 1. Assign manager or staff to a branch
    @PostMapping("/assign")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BranchStaffResponse> assignStaff(
            @Valid @RequestBody AssignStaffRequest request) {

        BranchStaffResponse response =
                branchStaffService.assignStaff(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    // 2. Get active employees by branch
    @GetMapping("/branch/{branchId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<List<BranchStaffResponse>> getStaffByBranch(
            @PathVariable @Positive Long branchId) {

        return ResponseEntity.ok(
                branchStaffService.getStaffByBranch(branchId)
        );
    }

    // 3. Get the logged-in employee's own active assignments
    @GetMapping("/my-assignments")
    @PreAuthorize("hasAnyRole('BRANCH_MANAGER', 'STAFF')")
    public ResponseEntity<List<BranchStaffResponse>> getMyAssignments(
            Authentication authentication) {

        return ResponseEntity.ok(
                branchStaffService.getMyAssignments(
                        authentication.getName()
                )
        );
    }

    // 4. Deactivate employee assignment
    @DeleteMapping("/{assignmentId}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<String> deactivateAssignment(
            @PathVariable @Positive Long assignmentId) {

        String message =
                branchStaffService.deactivateAssignment(assignmentId);

        return ResponseEntity.ok(message);
    }

    // 5. Reactivate employee assignment
    @PutMapping("/{assignmentId}/reactivate")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<BranchStaffResponse> reactivateAssignment(
            @PathVariable @Positive Long assignmentId) {

        BranchStaffResponse response =
                branchStaffService.reactivateAssignment(assignmentId);

        return ResponseEntity.ok(response);
    }
}
