
package com.brewops.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.BranchStaff;

@Repository
public interface BranchStaffRepository
        extends JpaRepository<BranchStaff, Long> {

    // Find all assignments for a branch
    @EntityGraph(attributePaths = {"branch", "user", "user.role"})
    List<BranchStaff> findByBranch_Id(Long branchId);

    // Find active assignments for a branch
    @EntityGraph(attributePaths = {"branch", "user", "user.role"})
    List<BranchStaff> findByBranch_IdAndActiveTrue(Long branchId);

    // Find active assignments for a user
    @EntityGraph(attributePaths = {"branch", "user", "user.role"})
    List<BranchStaff> findByUser_IdAndActiveTrue(Long userId);

    // Check whether an assignment already exists
    boolean existsByBranch_IdAndUser_Id(
            Long branchId,
            Long userId
    );

    // Find existing assignment, including inactive ones
    Optional<BranchStaff> findByBranch_IdAndUser_Id(
            Long branchId,
            Long userId
    );

    // Check active assignment
    boolean existsByBranch_IdAndUser_IdAndActiveTrue(
            Long branchId,
            Long userId
    );
}
