
package com.brewops.backend.dto;

import java.time.LocalDateTime;

public class BranchStaffResponse {

    private Long id;
    private Long branchId;
    private String branchName;
    private Long userId;
    private String userName;
    private String userEmail;
    private String role;
    private LocalDateTime assignedAt;
    private boolean active;

    public BranchStaffResponse(
            Long id,
            Long branchId,
            String branchName,
            Long userId,
            String userName,
            String userEmail,
            String role,
            LocalDateTime assignedAt,
            boolean active) {

        this.id = id;
        this.branchId = branchId;
        this.branchName = branchName;
        this.userId = userId;
        this.userName = userName;
        this.userEmail = userEmail;
        this.role = role;
        this.assignedAt = assignedAt;
        this.active = active;
    }

    public Long getId() {
        return id;
    }

    public Long getBranchId() {
        return branchId;
    }

    public String getBranchName() {
        return branchName;
    }

    public Long getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getUserEmail() {
        return userEmail;
    }

    public String getRole() {
        return role;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public boolean isActive() {
        return active;
    }
}
