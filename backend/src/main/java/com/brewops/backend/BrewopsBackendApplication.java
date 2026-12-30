
package com.brewops.backend;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import com.brewops.backend.service.DevelopmentInventoryBootstrapService;
import com.brewops.backend.service.RecipeCatalogBootstrapService;
import com.brewops.backend.service.RoleService;

@SpringBootApplication
public class BrewopsBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(BrewopsBackendApplication.class, args);
    }

    @Bean
    CommandLineRunner initializeApplication(
            RoleService roleService,
            RecipeCatalogBootstrapService recipeCatalogBootstrapService,
            DevelopmentInventoryBootstrapService
                    developmentInventoryBootstrapService) {

        return args -> {

            roleService.createDefaultRoles();

            recipeCatalogBootstrapService.initializeIngredients();

            recipeCatalogBootstrapService.initializeRecipes();

            developmentInventoryBootstrapService
                    .initializeDevelopmentInventory();
        };
    }
}
