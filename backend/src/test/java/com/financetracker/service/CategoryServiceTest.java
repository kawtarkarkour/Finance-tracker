package com.financetracker.service;

import com.financetracker.dto.request.CategoryRequest;
import com.financetracker.dto.response.CategoryResponse;
import com.financetracker.exception.CategoryInUseException;
import com.financetracker.exception.CategoryNotFoundException;
import com.financetracker.exception.DuplicateCategoryException;
import com.financetracker.model.Category;
import com.financetracker.model.TransactionType;
import com.financetracker.model.User;
import com.financetracker.repository.BudgetRepository;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock private CategoryRepository categoryRepository;
    @Mock private BudgetRepository budgetRepository;
    @Mock private TransactionRepository transactionRepository;
    @InjectMocks private CategoryService categoryService;

    private User user;
    private Category category;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("ada@example.com").build();
        category = Category.builder()
                .id(10L)
                .name("Groceries")
                .type(TransactionType.EXPENSE)
                .user(user)
                .build();
    }

    @Test
    void listsUsersCategoriesInRepositoryOrderAndMapsResponses() {
        when(categoryRepository.findAllByUserOrderByTypeAscNameAsc(user))
                .thenReturn(List.of(category));

        List<CategoryResponse> responses = categoryService.getCategories(user);

        assertEquals(1, responses.size());
        assertResponseMatches(responses.get(0), category);
        verify(categoryRepository).findAllByUserOrderByTypeAscNameAsc(user);
    }

    @Test
    void getsOnlyACategoryOwnedByTheCurrentUser() {
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(category));

        CategoryResponse response = categoryService.getCategory(10L, user);

        assertResponseMatches(response, category);
        verify(categoryRepository).findByIdAndUser(10L, user);
    }

    @Test
    void getUpdateAndDeleteRejectCategoriesNotOwnedByTheCurrentUser() {
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class, () -> categoryService.getCategory(10L, user));
        assertThrows(CategoryNotFoundException.class,
                () -> categoryService.updateCategory(10L, request(), user));
        assertThrows(CategoryNotFoundException.class,
                () -> categoryService.deleteCategory(10L, user));

        verify(categoryRepository, never()).save(any());
        verify(categoryRepository, never()).delete(any());
        verifyNoInteractions(budgetRepository, transactionRepository);
    }

    @Test
    void createsCategoryWithTrimmedNameAndRequestedType() {
        CategoryRequest request = request();
        request.setName("  Groceries  ");
        when(categoryRepository.existsByUserAndNameIgnoreCaseAndType(
                user, "Groceries", TransactionType.EXPENSE)).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category saved = invocation.getArgument(0);
            saved.setId(11L);
            return saved;
        });

        CategoryResponse response = categoryService.createCategory(request, user);

        assertEquals(11L, response.getId());
        assertEquals("Groceries", response.getName());
        assertEquals(TransactionType.EXPENSE, response.getType());
        verify(categoryRepository).save(argThat(saved ->
                saved.getName().equals("Groceries")
                        && saved.getType() == TransactionType.EXPENSE
                        && saved.getUser() == user));
    }

    @Test
    void createRejectsDuplicateNameAndType() {
        CategoryRequest request = request();
        when(categoryRepository.existsByUserAndNameIgnoreCaseAndType(
                user, "Groceries", TransactionType.EXPENSE)).thenReturn(true);

        assertThrows(DuplicateCategoryException.class,
                () -> categoryService.createCategory(request, user));

        verify(categoryRepository, never()).save(any());
    }

    @Test
    void updatesOwnedCategoryAndExcludesItselfFromDuplicateCheck() {
        CategoryRequest request = request();
        request.setName("  Household  ");
        request.setType(TransactionType.INCOME);
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByUserAndNameIgnoreCaseAndTypeAndIdNot(
                user, "Household", TransactionType.INCOME, 10L)).thenReturn(false);
        when(categoryRepository.save(category)).thenReturn(category);

        CategoryResponse response = categoryService.updateCategory(10L, request, user);

        assertEquals("Household", response.getName());
        assertEquals(TransactionType.INCOME, response.getType());
        verify(categoryRepository).existsByUserAndNameIgnoreCaseAndTypeAndIdNot(
                user, "Household", TransactionType.INCOME, 10L);
        verify(categoryRepository).save(category);
    }

    @Test
    void updateRejectsDuplicateNameAndType() {
        CategoryRequest request = request();
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(category));
        when(categoryRepository.existsByUserAndNameIgnoreCaseAndTypeAndIdNot(
                user, "Groceries", TransactionType.EXPENSE, 10L)).thenReturn(true);

        assertThrows(DuplicateCategoryException.class,
                () -> categoryService.updateCategory(10L, request, user));

        verify(categoryRepository, never()).save(any());
    }

    @Test
    void deletesCategoryWhenNoTransactionsOrBudgetsUseIt() {
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(category));
        when(transactionRepository.existsByCategory_IdAndUser(10L, user)).thenReturn(false);
        when(budgetRepository.existsByCategory_IdAndUser(10L, user)).thenReturn(false);

        categoryService.deleteCategory(10L, user);

        verify(transactionRepository).existsByCategory_IdAndUser(10L, user);
        verify(budgetRepository).existsByCategory_IdAndUser(10L, user);
        verify(categoryRepository).delete(category);
    }

    @Test
    void refusesDeletionWhenTransactionsOrBudgetsUseTheCategory() {
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(category));
        when(transactionRepository.existsByCategory_IdAndUser(10L, user)).thenReturn(true);

        assertThrows(CategoryInUseException.class,
                () -> categoryService.deleteCategory(10L, user));

        verifyNoInteractions(budgetRepository);
        verify(categoryRepository, never()).delete(any());

        when(transactionRepository.existsByCategory_IdAndUser(10L, user)).thenReturn(false);
        when(budgetRepository.existsByCategory_IdAndUser(10L, user)).thenReturn(true);

        assertThrows(CategoryInUseException.class,
                () -> categoryService.deleteCategory(10L, user));
        verify(categoryRepository, never()).delete(any());
    }

    private CategoryRequest request() {
        CategoryRequest request = new CategoryRequest();
        request.setName("Groceries");
        request.setType(TransactionType.EXPENSE);
        return request;
    }

    private void assertResponseMatches(CategoryResponse response, Category source) {
        assertEquals(source.getId(), response.getId());
        assertEquals(source.getName(), response.getName());
        assertEquals(source.getType(), response.getType());
    }
}
