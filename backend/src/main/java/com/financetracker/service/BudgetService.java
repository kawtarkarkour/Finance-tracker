package com.financetracker.service;

import com.financetracker.dto.request.BudgetRequest;
import com.financetracker.dto.response.BudgetResponse;
import com.financetracker.exception.BudgetNotFoundException;
import com.financetracker.exception.CategoryNotFoundException;
import com.financetracker.exception.CategoryTypeMismatchException;
import com.financetracker.exception.DuplicateBudgetException;
import com.financetracker.model.Budget;
import com.financetracker.model.Category;
import com.financetracker.model.TransactionType;
import com.financetracker.model.User;
import com.financetracker.repository.BudgetRepository;
import com.financetracker.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<BudgetResponse> getBudgets(User user) {
        return budgetRepository.findAllByUserOrderByMonthDescCategory_NameAsc(user).stream()
                .map(BudgetResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BudgetResponse getBudget(Long id, User user) {
        return BudgetResponse.from(findOwnedBudget(id, user));
    }

    @Transactional
    public BudgetResponse createBudget(BudgetRequest request, User user) {
        Category category = findExpenseCategory(request.getCategoryId(), user);
        LocalDate month = normalizeMonth(request.getMonth());
        ensureUniqueBudget(user, category, month, null);

        Budget budget = Budget.builder()
                .amount(request.getAmount())
                .month(month)
                .category(category)
                .user(user)
                .build();
        return BudgetResponse.from(budgetRepository.save(budget));
    }

    @Transactional
    public BudgetResponse updateBudget(Long id, BudgetRequest request, User user) {
        Budget budget = findOwnedBudget(id, user);
        Category category = findExpenseCategory(request.getCategoryId(), user);
        LocalDate month = normalizeMonth(request.getMonth());
        ensureUniqueBudget(user, category, month, id);

        budget.setAmount(request.getAmount());
        budget.setMonth(month);
        budget.setCategory(category);
        return BudgetResponse.from(budgetRepository.save(budget));
    }

    @Transactional
    public void deleteBudget(Long id, User user) {
        budgetRepository.delete(findOwnedBudget(id, user));
    }

    private Budget findOwnedBudget(Long id, User user) {
        return budgetRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new BudgetNotFoundException("Budget not found"));
    }

    private Category findExpenseCategory(Long categoryId, User user) {
        Category category = categoryRepository.findByIdAndUser(categoryId, user)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found"));
        if (category.getType() != TransactionType.EXPENSE) {
            throw new CategoryTypeMismatchException("Budgets can only be assigned to expense categories");
        }
        return category;
    }

    private LocalDate normalizeMonth(LocalDate month) {
        return month.withDayOfMonth(1);
    }

    private void ensureUniqueBudget(User user, Category category, LocalDate month, Long excludedId) {
        boolean exists = excludedId == null
                ? budgetRepository.existsByUserAndCategoryAndMonth(user, category, month)
                : budgetRepository.existsByUserAndCategoryAndMonthAndIdNot(user, category, month, excludedId);
        if (exists) {
            throw new DuplicateBudgetException("A budget already exists for this category and month");
        }
    }
}
