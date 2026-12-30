
package com.brewops.backend.service;

import com.brewops.backend.entity.Role;
import com.brewops.backend.entity.User;
import com.brewops.backend.repository.RoleRepository;
import com.brewops.backend.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminBootstrapService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${brewops.bootstrap-admin.email:}")
    private String adminEmail;

    @Value("${brewops.bootstrap-admin.password:}")
    private String adminPassword;

    public AdminBootstrapService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void createInitialAdmin() {

        if (userRepository.existsByRole_Name("SUPER_ADMIN")) {
            System.out.println("SUPER_ADMIN already exists. Bootstrap skipped.");
            return;
        }

        if (adminEmail == null || adminEmail.isBlank()
                || adminPassword == null || adminPassword.isBlank()) {

            System.out.println("Admin bootstrap skipped. Environment variables are missing.");
            return;
        }

        if (userRepository.existsByEmail(adminEmail)) {
            throw new IllegalStateException(
                "Bootstrap admin email already belongs to another user."
            );
        }

        Role adminRole = roleRepository.findByName("SUPER_ADMIN")
                .orElseThrow(() -> new IllegalStateException(
                    "SUPER_ADMIN role not found."
                ));

        User admin = new User();

        admin.setName("System Administrator");
        admin.setEmail(adminEmail);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole(adminRole);

        userRepository.save(admin);

        System.out.println("Initial SUPER_ADMIN account created successfully.");
    }
}
