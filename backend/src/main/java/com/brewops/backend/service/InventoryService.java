
package com.brewops.backend.service;

import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.InventoryRequest;
import com.brewops.backend.dto.InventoryResponse;
import com.brewops.backend.dto.StockUpdateRequest;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.Ingredient;
import com.brewops.backend.entity.Inventory;
import com.brewops.backend.entity.InventoryTransactionType;
import com.brewops.backend.entity.User;
import com.brewops.backend.exception.ResourceNotFoundException;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.IngredientRepository;
import com.brewops.backend.repository.InventoryRepository;
import com.brewops.backend.repository.UserRepository;

@Service
public class InventoryService {

    private final InventoryRepository inventoryRepository;
    private final BranchRepository branchRepository;
    private final IngredientRepository ingredientRepository;
    private final InventoryTransactionService transactionService;
    private final BranchStaffRepository branchStaffRepository;
    private final UserRepository userRepository;

    public InventoryService(
            InventoryRepository inventoryRepository,
            BranchRepository branchRepository,
            IngredientRepository ingredientRepository,
            InventoryTransactionService transactionService,
            BranchStaffRepository branchStaffRepository,
            UserRepository userRepository) {

        this.inventoryRepository = inventoryRepository;
        this.branchRepository = branchRepository;
        this.ingredientRepository = ingredientRepository;
        this.transactionService = transactionService;
        this.branchStaffRepository = branchStaffRepository;
        this.userRepository = userRepository;
    }

    // 1. Create inventory - SUPER_ADMIN only
    @Transactional
    public InventoryResponse createInventory(InventoryRequest request) {

        requireRole("SUPER_ADMIN");

        Branch branch = branchRepository.findById(request.getBranchId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Branch not found"));

        if (!branch.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot create inventory for inactive branch");
        }

        Ingredient ingredient = ingredientRepository.findById(
                request.getIngredientId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Ingredient not found"));

        if (!ingredient.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot create inventory for inactive ingredient");
        }

        if (inventoryRepository.findByBranch_IdAndIngredient_Id(
                request.getBranchId(),
                request.getIngredientId()).isPresent()) {

            throw new IllegalArgumentException(
                    "Inventory already exists for this ingredient and branch");
        }

        Inventory inventory = new Inventory();
        inventory.setBranch(branch);
        inventory.setIngredient(ingredient);
        inventory.setAvailableQuantity(request.getAvailableQuantity());
        inventory.setMinimumStockLevel(request.getMinimumStockLevel());

        return convertToResponse(inventoryRepository.save(inventory));
    }

    // 2. Get all inventory accessible to the current user
    @Transactional(readOnly = true)
    public List<InventoryResponse> getAllInventory() {

        List<Inventory> inventories;

        if (hasRole("SUPER_ADMIN") || hasRole("BUSINESS_ANALYST")) {

            inventories = inventoryRepository.findAll();

        } else if (hasRole("BRANCH_MANAGER") || hasRole("STAFF")) {

            Long userId = getCurrentUserId();

            List<Long> branchIds = branchStaffRepository
                    .findByUser_IdAndActiveTrue(userId)
                    .stream()
                    .map(assignment -> assignment.getBranch().getId())
                    .toList();

            inventories = branchIds.isEmpty()
                    ? List.of()
                    : inventoryRepository.findByBranch_IdIn(branchIds);

        } else {
            throw new AccessDeniedException("Inventory access denied");
        }

        return inventories.stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 3. Get inventory by ID
    @Transactional(readOnly = true)
    public InventoryResponse getInventoryById(Long id) {

        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Inventory not found"));

        verifyBranchAccess(inventory.getBranch().getId());

        return convertToResponse(inventory);
    }

    // 4. Get inventory by branch
    @Transactional(readOnly = true)
    public List<InventoryResponse> getInventoryByBranch(Long branchId) {

        if (!branchRepository.existsById(branchId)) {
            throw new ResourceNotFoundException("Branch not found");
        }

        verifyBranchAccess(branchId);

        return inventoryRepository.findByBranch_Id(branchId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 5. Get low-stock inventory
    @Transactional(readOnly = true)
    public List<InventoryResponse> getLowStockInventory() {

        return getAllInventory().stream()
                .filter(inventory ->
                        inventory.getAvailableQuantity()
                                .compareTo(inventory.getMinimumStockLevel()) <= 0)
                .toList();
    }

    // 6. Stock-In with pessimistic locking
    @Transactional
    public InventoryResponse stockIn(StockUpdateRequest request) {

        verifyStockWriteAccess(request.getBranchId());

        Inventory inventory = inventoryRepository
                .findByBranchAndIngredientForUpdate(
                        request.getBranchId(),
                        request.getIngredientId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Inventory record not found"));

        var previousQuantity = inventory.getAvailableQuantity();

        inventory.setAvailableQuantity(
                previousQuantity.add(request.getQuantity()));

        Inventory savedInventory = inventoryRepository.save(inventory);

        transactionService.recordTransaction(
                savedInventory.getBranch(),
                savedInventory.getIngredient(),
                InventoryTransactionType.STOCK_IN,
                request.getQuantity(),
                previousQuantity,
                savedInventory.getAvailableQuantity(),
                "Manual stock addition"
        );

        return convertToResponse(savedInventory);
    }

    // 7. Stock-Out with pessimistic locking
    @Transactional
    public InventoryResponse stockOut(StockUpdateRequest request) {

        verifyStockWriteAccess(request.getBranchId());

        Inventory inventory = inventoryRepository
                .findByBranchAndIngredientForUpdate(
                        request.getBranchId(),
                        request.getIngredientId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Inventory record not found"));

        var previousQuantity = inventory.getAvailableQuantity();

        if (previousQuantity.compareTo(request.getQuantity()) < 0) {
            throw new IllegalArgumentException("Insufficient stock available");
        }

        inventory.setAvailableQuantity(
                previousQuantity.subtract(request.getQuantity()));

        Inventory savedInventory = inventoryRepository.save(inventory);

        transactionService.recordTransaction(
                savedInventory.getBranch(),
                savedInventory.getIngredient(),
                InventoryTransactionType.STOCK_OUT,
                request.getQuantity(),
                previousQuantity,
                savedInventory.getAvailableQuantity(),
                "Manual stock deduction"
        );

        return convertToResponse(savedInventory);
    }

    // 8. Verify branch access
    // SUPER_ADMIN and BUSINESS_ANALYST: all branches
    // BRANCH_MANAGER and STAFF: assigned branches only
    private void verifyBranchAccess(Long branchId) {

        if (hasRole("SUPER_ADMIN") || hasRole("BUSINESS_ANALYST")) {
            return;
        }

        if (!hasRole("BRANCH_MANAGER") && !hasRole("STAFF")) {
            throw new AccessDeniedException("Inventory access denied");
        }

        Long userId = getCurrentUserId();

        boolean assigned = branchStaffRepository
                .existsByBranch_IdAndUser_IdAndActiveTrue(
                        branchId, userId);

        if (!assigned) {
            throw new AccessDeniedException(
                    "You do not have access to this branch's inventory");
        }
    }

    // 9. Verify stock update permissions
    // STAFF can view inventory but cannot manually update stock
    private void verifyStockWriteAccess(Long branchId) {

        if (!hasRole("SUPER_ADMIN") && !hasRole("BRANCH_MANAGER")) {
            throw new AccessDeniedException(
                    "You do not have permission to update inventory");
        }

        Branch branch = branchRepository.findById(branchId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Branch not found"));

        if (!branch.isActive()) {
            throw new IllegalArgumentException(
                    "Cannot update inventory for inactive branch");
        }

        if (hasRole("BRANCH_MANAGER")) {
            verifyBranchAccess(branchId);
        }
    }

    // 10. Find inventory record
    private Inventory getInventoryRecord(
            Long branchId, Long ingredientId) {

        return inventoryRepository
                .findByBranch_IdAndIngredient_Id(branchId, ingredientId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Inventory record not found"));
    }

    // 11. Get authenticated user ID
    private Long getCurrentUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AccessDeniedException("Authentication required");
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new AccessDeniedException("User not found"));

        return user.getId();
    }

    // 12. Check user role
    private boolean hasRole(String role) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                && authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_" + role));
    }

    // 13. Require a specific role
    private void requireRole(String role) {

        if (!hasRole(role)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    // 14. Convert entity to response
    private InventoryResponse convertToResponse(Inventory inventory) {

        boolean lowStock = inventory.getAvailableQuantity()
                .compareTo(inventory.getMinimumStockLevel()) <= 0;

        return new InventoryResponse(
                inventory.getId(),
                inventory.getBranch().getId(),
                inventory.getBranch().getBranchName(),
                inventory.getIngredient().getId(),
                inventory.getIngredient().getIngredientName(),
                inventory.getIngredient().getUnit(),
                inventory.getAvailableQuantity(),
                inventory.getMinimumStockLevel(),
                lowStock,
                inventory.getCreatedAt(),
                inventory.getUpdatedAt()
        );
    }
}
