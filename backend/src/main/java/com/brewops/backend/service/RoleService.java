package com.brewops.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.entity.Role;
import com.brewops.backend.repository.RoleRepository;

@Service
public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Transactional
    public void createDefaultRoles() {

        List<String> defaultRoles = List.of(
                "SUPER_ADMIN",
                "BRANCH_MANAGER",
                "STAFF",
                "BUSINESS_ANALYST",
                "CUSTOMER"
        );

        for (String roleName : defaultRoles) {

            if (roleRepository.findByName(roleName).isEmpty()) {

                Role role = new Role(roleName);

                roleRepository.save(role);

                System.out.println("Created role: " + roleName);
            }
        }
    }
}