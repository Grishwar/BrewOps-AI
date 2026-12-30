
package com.brewops.backend.service;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.AssignStaffRequest;
import com.brewops.backend.dto.BranchStaffResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.BranchStaff;
import com.brewops.backend.entity.User;
import com.brewops.backend.exception.ResourceNotFoundException;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.UserRepository;

@Service
@Transactional(readOnly = true)
public class BranchStaffService {

    private final BranchStaffRepository branchStaffRepository;
    private final BranchRepository branchRepository;
    private final UserRepository userRepository;

    public BranchStaffService(
            BranchStaffRepository branchStaffRepository,
            BranchRepository branchRepository,
            UserRepository userRepository) {

        this.branchStaffRepository = branchStaffRepository;
        this.branchRepository = branchRepository;
        this.userRepository = userRepository;
    }

    // Validate assignable roles
    private boolean isAssignableRole(String roleName) {

        if (roleName == null) {
            return false;
        }

        String normalizedRole =
                roleName.trim().toUpperCase(Locale.ROOT);

        return normalizedRole.equals("BRANCH_MANAGER")
                || normalizedRole.equals("STAFF");
    }

    // Validate user role
    private void validateAssignableRole(User user) {

        if (user.getRole() == null ||
                !isAssignableRole(user.getRole().getName())) {

            throw new IllegalArgumentException(
                    "Only BRANCH_MANAGER or STAFF users can be assigned"
            );
        }
    }

    // 1. Assign manager or staff to a branch
    @Transactional
    public BranchStaffResponse assignStaff(
            AssignStaffRequest request) {

        Branch branch = branchRepository
                .findById(request.getBranchId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Branch not found with ID: "
                                        + request.getBranchId()
                        )
                );

        if (!branch.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot assign staff to an inactive branch"
            );
        }

        User user = userRepository
                .findById(request.getUserId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "User not found with ID: "
                                        + request.getUserId()
                        )
                );

        if (!user.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot assign an inactive user to a branch"
            );
        }

        validateAssignableRole(user);

        // Find existing assignment, including inactive records
        BranchStaff assignment = branchStaffRepository
                .findByBranch_IdAndUser_Id(
                        branch.getId(),
                        user.getId()
                )
                .orElse(null);

        if (assignment != null) {

            if (assignment.isActive()) {
                throw new IllegalArgumentException(
                        "User is already assigned to this branch"
                );
            }

            // Reactivate previous assignment
            assignment.setActive(true);

        } else {

            assignment = new BranchStaff();
            assignment.setBranch(branch);
            assignment.setUser(user);
        }

        BranchStaff savedAssignment =
                branchStaffRepository.save(assignment);

        return convertToResponse(savedAssignment);
    }

    // 2. Get active employees assigned to a branch
    public List<BranchStaffResponse> getStaffByBranch(
            Long branchId) {

        Branch branch = branchRepository
                .findById(branchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Branch not found with ID: " + branchId
                        )
                );

        if (!branch.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot retrieve staff for an inactive branch"
            );
        }

        return branchStaffRepository
                .findByBranch_IdAndActiveTrue(branchId)
                .stream()
                .filter(assignment ->
                        assignment.getUser().isActive())
                .filter(assignment ->
                        assignment.getUser().getRole() != null
                        && isAssignableRole(
                                assignment.getUser()
                                        .getRole().getName()
                        ))
                .map(this::convertToResponse)
                .toList();
    }

    // 3. Get the logged-in employee's own active branch assignments
    public List<BranchStaffResponse> getMyAssignments(String email) {

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found")
                );

        if (!user.isActive()) {
            throw new IllegalArgumentException(
                    "User account is inactive"
            );
        }

        if (user.getRole() == null ||
                !isAssignableRole(user.getRole().getName())) {

            throw new IllegalArgumentException(
                    "Only BRANCH_MANAGER or STAFF users can access assignments"
            );
        }

        return branchStaffRepository
                .findByUser_IdAndActiveTrue(user.getId())
                .stream()
                .filter(assignment ->
                        assignment.getBranch().isActive())
                .map(this::convertToResponse)
                .toList();
    }

    // 4. Deactivate employee assignment
    @Transactional
    public String deactivateAssignment(Long assignmentId) {

        BranchStaff assignment = branchStaffRepository
                .findById(assignmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Assignment not found with ID: "
                                        + assignmentId
                        )
                );

        if (!assignment.isActive()) {
            throw new IllegalArgumentException(
                    "Assignment is already inactive"
            );
        }

        assignment.setActive(false);

        branchStaffRepository.save(assignment);

        return "Employee assignment deactivated successfully";
    }

    // 5. Reactivate employee assignment
    @Transactional
    public BranchStaffResponse reactivateAssignment(
            Long assignmentId) {

        BranchStaff assignment = branchStaffRepository
                .findById(assignmentId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Assignment not found with ID: "
                                        + assignmentId
                        )
                );

        if (assignment.isActive()) {
            throw new IllegalArgumentException(
                    "Assignment is already active"
            );
        }

        if (!assignment.getBranch().isActive()) {
            throw new IllegalArgumentException(
                    "Cannot reactivate assignment for an inactive branch"
            );
        }

        User user = assignment.getUser();

        if (!user.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot reactivate assignment for an inactive user"
            );
        }

        // Check role again before reactivation
        validateAssignableRole(user);

        assignment.setActive(true);

        BranchStaff savedAssignment =
                branchStaffRepository.save(assignment);

        return convertToResponse(savedAssignment);
    }

    // 6. Convert entity into response DTO
    private BranchStaffResponse convertToResponse(
            BranchStaff assignment) {

        Branch branch = assignment.getBranch();
        User user = assignment.getUser();

        return new BranchStaffResponse(
                assignment.getId(),
                branch.getId(),
                branch.getBranchName(),
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole().getName(),
                assignment.getAssignedAt(),
                assignment.isActive()
        );
    }
}
