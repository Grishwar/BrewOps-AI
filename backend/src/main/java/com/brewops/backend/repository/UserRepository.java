
package com.brewops.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.brewops.backend.entity.User;

public interface UserRepository extends JpaRepository<User, Long> {

    // Find user by email
    Optional<User> findByEmail(String email);

    // Check whether email exists
    boolean existsByEmail(String email);

    // Case-insensitive email lookup
    Optional<User> findByEmailIgnoreCase(String email);

    // Case-insensitive email existence check
    boolean existsByEmailIgnoreCase(String email);

    // Check whether a user exists with a particular role
    boolean existsByRole_Name(String roleName);

    // Count active users belonging to specified roles
    long countByActiveTrueAndRole_NameIn(List<String> roleNames);
}
