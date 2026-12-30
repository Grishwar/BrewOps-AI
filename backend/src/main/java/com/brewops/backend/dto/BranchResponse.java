
package com.brewops.backend.dto;

import java.time.LocalDateTime;

public class BranchResponse {

    private Long id;
    private String branchName;
    private String branchCode;
    private String address;
    private String city;
    private String state;
    private String postalCode;
    private String phoneNumber;
    private String email;
    private boolean active;
    private LocalDateTime createdAt;

    public BranchResponse(
            Long id,
            String branchName,
            String branchCode,
            String address,
            String city,
            String state,
            String postalCode,
            String phoneNumber,
            String email,
            boolean active,
            LocalDateTime createdAt) {

        this.id = id;
        this.branchName = branchName;
        this.branchCode = branchCode;
        this.address = address;
        this.city = city;
        this.state = state;
        this.postalCode = postalCode;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.active = active;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public String getBranchName() { return branchName; }
    public String getBranchCode() { return branchCode; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getPostalCode() { return postalCode; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getEmail() { return email; }
    public boolean isActive() { return active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
