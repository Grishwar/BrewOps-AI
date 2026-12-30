
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.Ingredient;
import com.brewops.backend.entity.Inventory;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.IngredientRepository;
import com.brewops.backend.repository.InventoryRepository;

@Service
public class DevelopmentInventoryBootstrapService {

    private final BranchRepository branchRepository;
    private final IngredientRepository ingredientRepository;
    private final InventoryRepository inventoryRepository;

    @Value("${brewops.bootstrap.inventory.enabled:false}")
    private boolean enabled;

    public DevelopmentInventoryBootstrapService(
            BranchRepository branchRepository,
            IngredientRepository ingredientRepository,
            InventoryRepository inventoryRepository) {

        this.branchRepository = branchRepository;
        this.ingredientRepository = ingredientRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional
    public void initializeDevelopmentInventory() {

        if (!enabled) {
            System.out.println(
                    "Development inventory bootstrap is disabled.");
            return;
        }

        List<Branch> branches = branchRepository.findByActiveTrue();
        List<Ingredient> ingredients = ingredientRepository.findAll();

        int created = 0;
        int skipped = 0;

        for (Branch branch : branches) {

            for (Ingredient ingredient : ingredients) {

                if (!ingredient.isActive()) {
                    skipped++;
                    continue;
                }

                boolean exists = inventoryRepository
                        .findByBranch_IdAndIngredient_Id(
                                branch.getId(),
                                ingredient.getId())
                        .isPresent();

                if (exists) {
                    skipped++;
                    continue;
                }

                BigDecimal quantity =
                        getTestQuantity(ingredient.getIngredientCode());

                if (quantity == null) {
                    skipped++;
                    continue;
                }

                Inventory inventory = new Inventory();

                inventory.setBranch(branch);
                inventory.setIngredient(ingredient);
                inventory.setAvailableQuantity(quantity);
                inventory.setMinimumStockLevel(
                        getMinimumStockLevel(
                                ingredient.getIngredientCode()));

                inventoryRepository.save(inventory);

                created++;

                System.out.println(
                        "Created development inventory: "
                        + branch.getBranchName()
                        + " | "
                        + ingredient.getIngredientName()
                        + " | "
                        + quantity
                        + " "
                        + ingredient.getUnit());
            }
        }

        System.out.println(
                "Development inventory bootstrap completed. "
                + "Created: " + created
                + ", Skipped existing/inactive: " + skipped);
    }

    private BigDecimal getTestQuantity(String code) {

        return switch (code) {

            case "ING001" -> new BigDecimal("5000");
            case "ING002" -> new BigDecimal("10000");
            case "ING003" -> new BigDecimal("15000");
            case "ING004" -> new BigDecimal("2000");
            case "ING005" -> new BigDecimal("2000");
            case "ING006" -> new BigDecimal("1000");
            case "ING007" -> new BigDecimal("500");
            case "ING008" -> new BigDecimal("1000");
            case "ING009" -> new BigDecimal("3000");
            case "ING010" -> new BigDecimal("100");
            case "ING011" -> new BigDecimal("5000");
            case "ING012" -> new BigDecimal("2000");
            case "ING013" -> new BigDecimal("2000");
            case "ING014" -> new BigDecimal("2000");
            case "ING015" -> new BigDecimal("1000");
            case "ING016" -> new BigDecimal("1000");
            case "ING017" -> new BigDecimal("500");
            case "ING018" -> new BigDecimal("1000");
            case "ING019" -> new BigDecimal("2000");
            case "ING020" -> new BigDecimal("1000");
            case "ING021" -> new BigDecimal("500");
            case "ING022" -> new BigDecimal("500");

            default -> null;
        };
    }

    private BigDecimal getMinimumStockLevel(String code) {

        return switch (code) {

            case "ING001" -> new BigDecimal("500");
            case "ING002" -> new BigDecimal("1000");
            case "ING003" -> new BigDecimal("1500");
            case "ING004" -> new BigDecimal("400");
            case "ING005" -> new BigDecimal("50");
            case "ING006" -> new BigDecimal("50");
            case "ING007" -> new BigDecimal("20");
            case "ING008" -> new BigDecimal("30");
            case "ING009" -> new BigDecimal("100");
            case "ING010" -> new BigDecimal("10");
            case "ING011" -> new BigDecimal("500");
            case "ING012" -> new BigDecimal("200");
            case "ING013" -> new BigDecimal("200");
            case "ING014" -> new BigDecimal("200");
            case "ING015" -> new BigDecimal("100");
            case "ING016" -> new BigDecimal("100");
            case "ING017" -> new BigDecimal("50");
            case "ING018" -> new BigDecimal("100");
            case "ING019" -> new BigDecimal("200");
            case "ING020" -> new BigDecimal("100");
            case "ING021" -> new BigDecimal("50");
            case "ING022" -> new BigDecimal("50");

            default -> BigDecimal.ONE;
        };
    }
}
