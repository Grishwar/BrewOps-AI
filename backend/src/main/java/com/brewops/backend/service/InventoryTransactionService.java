
package com.brewops.backend.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.brewops.backend.dto.InventoryTransactionResponse;
import com.brewops.backend.entity.Branch;
import com.brewops.backend.entity.Ingredient;
import com.brewops.backend.entity.InventoryTransaction;
import com.brewops.backend.entity.InventoryTransactionType;
import com.brewops.backend.entity.User;
import com.brewops.backend.exception.ResourceNotFoundException;
import com.brewops.backend.repository.BranchRepository;
import com.brewops.backend.repository.BranchStaffRepository;
import com.brewops.backend.repository.InventoryTransactionRepository;
import com.brewops.backend.repository.UserRepository;

@Service
@Transactional
public class InventoryTransactionService {

    private final InventoryTransactionRepository transactionRepository;
    private final BranchStaffRepository branchStaffRepository;
    private final UserRepository userRepository;
    private final BranchRepository branchRepository;

    public InventoryTransactionService(
            InventoryTransactionRepository transactionRepository,
            BranchStaffRepository branchStaffRepository,
            UserRepository userRepository,
            BranchRepository branchRepository) {

        this.transactionRepository = transactionRepository;
        this.branchStaffRepository = branchStaffRepository;
        this.userRepository = userRepository;
        this.branchRepository = branchRepository;
    }

    // 1. Record inventory transaction
    public InventoryTransactionResponse recordTransaction(
            Branch branch,
            Ingredient ingredient,
            InventoryTransactionType transactionType,
            BigDecimal quantity,
            BigDecimal previousQuantity,
            BigDecimal newQuantity,
            String reason) {

        InventoryTransaction transaction = new InventoryTransaction();

        transaction.setBranch(branch);
        transaction.setIngredient(ingredient);
        transaction.setTransactionType(transactionType);
        transaction.setQuantity(quantity);
        transaction.setPreviousQuantity(previousQuantity);
        transaction.setNewQuantity(newQuantity);
        transaction.setReason(reason);

        InventoryTransaction saved =
                transactionRepository.save(transaction);

        return convertToResponse(saved);
    }

    // 2. Get all accessible transactions
    @Transactional(readOnly = true)
    public List<InventoryTransactionResponse> getAllTransactions() {

        List<InventoryTransaction> transactions;

        if (hasGlobalAccess()) {
            transactions = transactionRepository.findAll();
        } else if (hasRole("BRANCH_MANAGER")) {

            List<Long> branchIds = getAssignedBranchIds();

            transactions = branchIds.isEmpty()
                    ? List.of()
                    : transactionRepository.findByBranch_IdIn(branchIds);

        } else {
            throw new AccessDeniedException(
                    "Inventory transaction access denied");
        }

        return transactions.stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 3. Get transactions by branch
    @Transactional(readOnly = true)
    public List<InventoryTransactionResponse> getTransactionsByBranch(
            Long branchId) {

        verifyBranchAccess(branchId);

        return transactionRepository.findByBranch_Id(branchId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 4. Get transactions by ingredient
    @Transactional(readOnly = true)
    public List<InventoryTransactionResponse> getTransactionsByIngredient(
            Long ingredientId) {

        List<InventoryTransaction> transactions;

        if (hasGlobalAccess()) {
            transactions =
                    transactionRepository.findByIngredient_Id(ingredientId);

        } else if (hasRole("BRANCH_MANAGER")) {

            List<Long> branchIds = getAssignedBranchIds();

            transactions = branchIds.isEmpty()
                    ? List.of()
                    : transactionRepository
                            .findByBranch_IdInAndIngredient_Id(
                                    branchIds, ingredientId);

        } else {
            throw new AccessDeniedException(
                    "Inventory transaction access denied");
        }

        return transactions.stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 5. Get transactions by branch and ingredient
    @Transactional(readOnly = true)
    public List<InventoryTransactionResponse>
            getTransactionsByBranchAndIngredient(
                    Long branchId,
                    Long ingredientId) {

        verifyBranchAccess(branchId);

        return transactionRepository
                .findByBranch_IdAndIngredient_Id(
                        branchId, ingredientId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // 6. Verify branch access
    private void verifyBranchAccess(Long branchId) {

        if (!branchRepository.existsById(branchId)) {
            throw new ResourceNotFoundException("Branch not found");
        }

        if (hasGlobalAccess()) {
            return;
        }

        if (!hasRole("BRANCH_MANAGER")) {
            throw new AccessDeniedException(
                    "Inventory transaction access denied");
        }

        Long userId = getCurrentUserId();

        boolean assigned = branchStaffRepository
                .existsByBranch_IdAndUser_IdAndActiveTrue(
                        branchId, userId);

        if (!assigned) {
            throw new AccessDeniedException(
                    "You do not have access to this branch's transactions");
        }
    }

    // 7. Get assigned branch IDs
    private List<Long> getAssignedBranchIds() {

        Long userId = getCurrentUserId();

        return branchStaffRepository
                .findByUser_IdAndActiveTrue(userId)
                .stream()
                .map(assignment -> assignment.getBranch().getId())
                .toList();
    }

    // 8. Get authenticated user ID
    private Long getCurrentUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Authentication required");
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new AccessDeniedException("User not found"));

        return user.getId();
    }

    // 9. Check global access
    private boolean hasGlobalAccess() {
        return hasRole("SUPER_ADMIN")
                || hasRole("BUSINESS_ANALYST");
    }

    // 10. Check user role
    private boolean hasRole(String role) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return authentication != null
                && authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_" + role));
    }

    // 11. Convert entity to response
    private InventoryTransactionResponse convertToResponse(
            InventoryTransaction transaction) {

        return new InventoryTransactionResponse(
                transaction.getId(),
                transaction.getBranch().getId(),
                transaction.getBranch().getBranchName(),
                transaction.getIngredient().getId(),
                transaction.getIngredient().getIngredientName(),
                transaction.getTransactionType(),
                transaction.getQuantity(),
                transaction.getPreviousQuantity(),
                transaction.getNewQuantity(),
                transaction.getReason(),
                transaction.getCreatedAt()
        );
    }
}
