
package com.brewops.backend.service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.BranchRequest;
import com.brewops.backend.dto.BranchResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.exception.DuplicateBranchException;
import com.brewops.backend.exception.ResourceNotFoundException;
import com.brewops.backend.repository.BranchRepository;

@Service
@Transactional(readOnly = true)
public class BranchService {

    private final BranchRepository branchRepository;

    public BranchService(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    // 1. Create a new branch
    @Transactional
    public BranchResponse createBranch(BranchRequest request) {

        String branchCode = request.getBranchCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (branchRepository.existsByBranchCode(branchCode)) {
            throw new DuplicateBranchException(
                    "Branch code already exists"
            );
        }

        Branch branch = new Branch();

        branch.setBranchName(request.getBranchName());
        branch.setBranchCode(branchCode);
        branch.setAddress(request.getAddress());
        branch.setCity(request.getCity());
        branch.setState(request.getState());
        branch.setPostalCode(request.getPostalCode());
        branch.setPhoneNumber(request.getPhoneNumber());
        branch.setEmail(request.getEmail());

        Branch savedBranch = branchRepository.save(branch);

        return convertToResponse(savedBranch);
    }

    // 2. Get all branches
    public List<BranchResponse> getAllBranches() {

        return branchRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 3. Get branch by ID
    public BranchResponse getBranchById(Long id) {

        Branch branch = branchRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Branch not found with ID: " + id
                        )
                );

        return convertToResponse(branch);
    }

    // 4. Update branch
    @Transactional
    public BranchResponse updateBranch(
            Long id,
            BranchRequest request) {

        Branch branch = branchRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Branch not found with ID: " + id
                        )
                );

        String newBranchCode = request.getBranchCode()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (!Objects.equals(
                branch.getBranchCode(), newBranchCode)
                && branchRepository.existsByBranchCode(newBranchCode)) {

            throw new DuplicateBranchException(
                    "Branch code already exists"
            );
        }

        branch.setBranchName(request.getBranchName());
        branch.setBranchCode(newBranchCode);
        branch.setAddress(request.getAddress());
        branch.setCity(request.getCity());
        branch.setState(request.getState());
        branch.setPostalCode(request.getPostalCode());
        branch.setPhoneNumber(request.getPhoneNumber());
        branch.setEmail(request.getEmail());

        Branch updatedBranch = branchRepository.save(branch);

        return convertToResponse(updatedBranch);
    }

    // 5. Soft delete (deactivate) branch
    @Transactional
    public String deleteBranch(Long id) {

        Branch branch = branchRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Branch not found with ID: " + id
                        )
                );

        if (!branch.isActive()) {
            throw new IllegalArgumentException(
                    "Branch is already inactive"
            );
        }

        branch.setActive(false);
        branchRepository.save(branch);

        return "Branch deactivated successfully";
    }

    // 6. Get only active branches
    public List<BranchResponse> getActiveBranches() {

        return branchRepository.findByActiveTrue()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 7. Activate an inactive branch
    @Transactional
    public BranchResponse activateBranch(Long id) {

        Branch branch = branchRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Branch not found with ID: " + id
                        )
                );

        if (branch.isActive()) {
            throw new IllegalArgumentException(
                    "Branch is already active"
            );
        }

        branch.setActive(true);

        Branch updatedBranch = branchRepository.save(branch);

        return convertToResponse(updatedBranch);
    }

    // 8. Convert Branch entity into response DTO
    private BranchResponse convertToResponse(Branch branch) {

        return new BranchResponse(
                branch.getId(),
                branch.getBranchName(),
                branch.getBranchCode(),
                branch.getAddress(),
                branch.getCity(),
                branch.getState(),
                branch.getPostalCode(),
                branch.getPhoneNumber(),
                branch.getEmail(),
                branch.isActive(),
                branch.getCreatedAt()
        );
    }
}
