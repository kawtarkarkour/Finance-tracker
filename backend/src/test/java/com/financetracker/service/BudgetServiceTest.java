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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

    @Mock private BudgetRepository budgetRepository;
    @Mock private CategoryRepository categoryRepository;
    @InjectMocks private BudgetService budgetService;

    private User user;
    private Category expenseCategory;
    private Budget budget;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("ada@example.com").build();
        expenseCategory = Category.builder()
                .id(10L)
                .name("Groceries")
                .type(TransactionType.EXPENSE)
                .user(user)
                .build();
        budget = Budget.builder()
                .id(20L)
                .amount(new BigDecimal("500.00"))
                .month(LocalDate.of(2026, 12, 1))
                .category(expenseCategory)
                .user(user)
                .build();
    }

    @Test
    void listsBudgetsForUserAndMapsResponses() {
        when(budgetRepository.findAllByUserOrderByMonthDescCategory_NameAsc(user))
                .thenReturn(List.of(budget));

        List<BudgetResponse> responses = budgetService.getBudgets(user);

        assertEquals(1, responses.size());
        assertResponseMatches(responses.get(0), budget);
        verify(budgetRepository).findAllByUserOrderByMonthDescCategory_NameAsc(user);
    }

    @Test
    void getsOnlyABudgetOwnedByTheCurrentUser() {
        when(budgetRepository.findByIdAndUser(20L, user)).thenReturn(Optional.of(budget));

        BudgetResponse response = budgetService.getBudget(20L, user);

        assertResponseMatches(response, budget);
        verify(budgetRepository).findByIdAndUser(20L, user);
    }

    @Test
    void getUpdateAndDeleteRejectBudgetsNotOwnedByTheCurrentUser() {
        when(budgetRepository.findByIdAndUser(20L, user)).thenReturn(Optional.empty());

        assertThrows(BudgetNotFoundException.class, () -> budgetService.getBudget(20L, user));
        assertThrows(BudgetNotFoundException.class,
                () -> budgetService.updateBudget(20L, request(), user));
        assertThrows(BudgetNotFoundException.class,
                () -> budgetService.deleteBudget(20L, user));

        verify(budgetRepository, never()).save(any());
        verify(budgetRepository, never()).delete(any());
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void createsBudgetForExpenseCategoryAndNormalizesMonthToFirstDay() {
        BudgetRequest request = request();
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(expenseCategory));
        when(budgetRepository.existsByUserAndCategoryAndMonth(
                user, expenseCategory, LocalDate.of(2026, 7, 1))).thenReturn(false);
        when(budgetRepository.save(any(Budget.class))).thenAnswer(invocation -> {
            Budget saved = invocation.getArgument(0);
            saved.setId(21L);
            return saved;
        });

        BudgetResponse response = budgetService.createBudget(request, user);

        assertEquals(21L, response.getId());
        assertEquals(new BigDecimal("750.00"), response.getAmount());
        assertEquals(LocalDate.of(2026, 7, 1), response.getMonth());
        assertEquals(10L, response.getCategoryId());
        assertEquals("Groceries", response.getCategoryName());
        verify(budgetRepository).existsByUserAndCategoryAndMonth(
                user, expenseCategory, LocalDate.of(2026, 7, 1));
        verify(budgetRepository).save(argThat(saved ->
                saved.getUser() == user
                        && saved.getCategory() == expenseCategory
                        && saved.getMonth().equals(LocalDate.of(2026, 7, 1))));
    }

    @Test
    void createRejectsMissingCategoryIncomeCategoryAndDuplicateBudget() {
        BudgetRequest request = request();
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.empty());
        assertThrows(CategoryNotFoundException.class,
                () -> budgetService.createBudget(request, user));

        Category incomeCategory = Category.builder()
                .id(10L)
                .name("Salary")
                .type(TransactionType.INCOME)
                .user(user)
                .build();
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(incomeCategory));
        assertThrows(CategoryTypeMismatchException.class,
                () -> budgetService.createBudget(request, user));

        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(expenseCategory));
        when(budgetRepository.existsByUserAndCategoryAndMonth(
                user, expenseCategory, LocalDate.of(2026, 7, 1))).thenReturn(true);
        assertThrows(DuplicateBudgetException.class,
                () -> budgetService.createBudget(request, user));
        verify(budgetRepository, never()).save(any());
    }

    @Test
    void updatesBudgetAndExcludesCurrentBudgetFromDuplicateCheck() {
        BudgetRequest request = request();
        request.setAmount(new BigDecimal("900.00"));
        request.setMonth(LocalDate.of(2026, 8, 24));
        when(budgetRepository.findByIdAndUser(20L, user)).thenReturn(Optional.of(budget));
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(expenseCategory));
        when(budgetRepository.existsByUserAndCategoryAndMonthAndIdNot(
                user, expenseCategory, LocalDate.of(2026, 8, 1), 20L)).thenReturn(false);
        when(budgetRepository.save(budget)).thenReturn(budget);

        BudgetResponse response = budgetService.updateBudget(20L, request, user);

        assertEquals(new BigDecimal("900.00"), response.getAmount());
        assertEquals(LocalDate.of(2026, 8, 1), response.getMonth());
        assertEquals(10L, response.getCategoryId());
        verify(budgetRepository).existsByUserAndCategoryAndMonthAndIdNot(
                user, expenseCategory, LocalDate.of(2026, 8, 1), 20L);
        verify(budgetRepository).save(budget);
    }

    @Test
    void updateRejectsMissingCategoryAndDuplicateBudget() {
        BudgetRequest request = request();
        when(budgetRepository.findByIdAndUser(20L, user)).thenReturn(Optional.of(budget));
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.empty());
        assertThrows(CategoryNotFoundException.class,
                () -> budgetService.updateBudget(20L, request, user));

        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(expenseCategory));
        when(budgetRepository.existsByUserAndCategoryAndMonthAndIdNot(
                user, expenseCategory, LocalDate.of(2026, 7, 1), 20L)).thenReturn(true);
        assertThrows(DuplicateBudgetException.class,
                () -> budgetService.updateBudget(20L, request, user));
        verify(budgetRepository, never()).save(any());
    }

    @Test
    void deletesTheOwnedBudget() {
        when(budgetRepository.findByIdAndUser(20L, user)).thenReturn(Optional.of(budget));

        budgetService.deleteBudget(20L, user);

        verify(budgetRepository).delete(budget);
    }

    private BudgetRequest request() {
        BudgetRequest request = new BudgetRequest();
        request.setAmount(new BigDecimal("750.00"));
        request.setMonth(LocalDate.of(2026, 7, 18));
        request.setCategoryId(10L);
        return request;
    }

    private void assertResponseMatches(BudgetResponse response, Budget source) {
        assertEquals(source.getId(), response.getId());
        assertEquals(source.getAmount(), response.getAmount());
        assertEquals(source.getMonth(), response.getMonth());
        assertEquals(source.getCategory().getId(), response.getCategoryId());
        assertEquals(source.getCategory().getName(), response.getCategoryName());
    }
}
