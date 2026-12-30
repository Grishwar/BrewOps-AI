
package com.brewops.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.brewops.backend.entity.Branch;

@Repository
public interface BranchRepository extends JpaRepository<Branch, Long> {

    // Find branch using branch code
    Optional<Branch> findByBranchCode(String branchCode);

    // Check whether branch code already exists
    boolean existsByBranchCode(String branchCode);

    // Find only active branches
    List<Branch> findByActiveTrue();

    // Count active branches without loading all branch records
    long countByActiveTrue();
}
