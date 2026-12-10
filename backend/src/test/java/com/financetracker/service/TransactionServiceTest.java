package com.financetracker.service;

import com.financetracker.dto.request.TransactionRequest;
import com.financetracker.dto.response.TransactionResponse;
import com.financetracker.exception.CategoryNotFoundException;
import com.financetracker.exception.CategoryTypeMismatchException;
import com.financetracker.exception.TransactionNotFoundException;
import com.financetracker.model.Category;
import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;
import com.financetracker.model.User;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.repository.TransactionRepository;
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
class TransactionServiceTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private CategoryRepository categoryRepository;
    @InjectMocks private TransactionService transactionService;

    private User user;
    private Category expenseCategory;
    private Transaction transaction;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1L).email("ada@example.com").build();
        expenseCategory = Category.builder()
                .id(10L)
                .name("Groceries")
                .type(TransactionType.EXPENSE)
                .user(user)
                .build();
        transaction = Transaction.builder()
                .id(20L)
                .amount(new BigDecimal("42.50"))
                .description("Weekly shop")
                .transactionDate(LocalDate.of(2026, 12, 8))
                .category(expenseCategory)
                .type(TransactionType.EXPENSE)
                .user(user)
                .build();
    }

    @Test
    void listsUsersTransactionsInRepositoryOrderAndMapsResponses() {
        when(transactionRepository.findAllByUserOrderByTransactionDateDesc(user))
                .thenReturn(List.of(transaction));

        List<TransactionResponse> responses = transactionService.getTransactions(user);

        assertEquals(1, responses.size());
        assertResponseMatches(responses.get(0), transaction);
        verify(transactionRepository).findAllByUserOrderByTransactionDateDesc(user);
    }

    @Test
    void getsOnlyATransactionOwnedByTheCurrentUser() {
        when(transactionRepository.findByIdAndUser(20L, user)).thenReturn(Optional.of(transaction));

        TransactionResponse response = transactionService.getTransaction(20L, user);

        assertResponseMatches(response, transaction);
        verify(transactionRepository).findByIdAndUser(20L, user);
    }

    @Test
    void getUpdateAndDeleteRejectTransactionsNotOwnedByTheCurrentUser() {
        when(transactionRepository.findByIdAndUser(20L, user)).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class,
                () -> transactionService.getTransaction(20L, user));
        assertThrows(TransactionNotFoundException.class,
                () -> transactionService.updateTransaction(20L, request(), user));
        assertThrows(TransactionNotFoundException.class,
                () -> transactionService.deleteTransaction(20L, user));

        verify(transactionRepository, never()).save(any());
        verify(transactionRepository, never()).delete(any());
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void createsTransactionForMatchingUserCategoryAndDefaultsDateToToday() {
        TransactionRequest request = request();
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(expenseCategory));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction saved = invocation.getArgument(0);
            saved.setId(21L);
            return saved;
        });

        TransactionResponse response = transactionService.createTransaction(request, user);

        assertEquals(21L, response.getId());
        assertEquals(new BigDecimal("42.50"), response.getAmount());
        assertEquals("Weekly shop", response.getDescription());
        assertEquals(LocalDate.now(), response.getTransactionDate());
        assertEquals(10L, response.getCategoryId());
        assertEquals("Groceries", response.getCategoryName());
        assertEquals(TransactionType.EXPENSE, response.getType());
        verify(categoryRepository).findByIdAndUser(10L, user);
        verify(transactionRepository).save(argThat(saved ->
                saved.getUser() == user
                        && saved.getCategory() == expenseCategory
                        && saved.getTransactionDate().equals(LocalDate.now())));
    }

    @Test
    void createAndUpdateRequireAnExistingCategoryOwnedByUser() {
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class,
                () -> transactionService.createTransaction(request(), user));

        when(transactionRepository.findByIdAndUser(20L, user)).thenReturn(Optional.of(transaction));
        assertThrows(CategoryNotFoundException.class,
                () -> transactionService.updateTransaction(20L, request(), user));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void rejectsTransactionTypeThatDoesNotMatchItsCategory() {
        TransactionRequest request = request();
        request.setType(TransactionType.INCOME);
        when(categoryRepository.findByIdAndUser(10L, user)).thenReturn(Optional.of(expenseCategory));

        assertThrows(CategoryTypeMismatchException.class,
                () -> transactionService.createTransaction(request, user));

        when(transactionRepository.findByIdAndUser(20L, user)).thenReturn(Optional.of(transaction));
        assertThrows(CategoryTypeMismatchException.class,
                () -> transactionService.updateTransaction(20L, request, user));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void updatesOwnedTransactionFieldsAndCategory() {
        Category newCategory = Category.builder()
                .id(11L)
                .name("Transport")
                .type(TransactionType.INCOME)
                .user(user)
                .build();
        TransactionRequest request = request();
        request.setAmount(new BigDecimal("125.00"));
        request.setDescription("Reimbursement");
        request.setCategoryId(11L);
        request.setType(TransactionType.INCOME);
        when(transactionRepository.findByIdAndUser(20L, user)).thenReturn(Optional.of(transaction));
        when(categoryRepository.findByIdAndUser(11L, user)).thenReturn(Optional.of(newCategory));
        when(transactionRepository.save(transaction)).thenReturn(transaction);

        TransactionResponse response = transactionService.updateTransaction(20L, request, user);

        assertEquals(new BigDecimal("125.00"), response.getAmount());
        assertEquals("Reimbursement", response.getDescription());
        assertEquals(11L, response.getCategoryId());
        assertEquals("Transport", response.getCategoryName());
        assertEquals(TransactionType.INCOME, response.getType());
        assertEquals(LocalDate.of(2026, 12, 8), response.getTransactionDate());
        verify(transactionRepository).save(transaction);
    }

    @Test
    void deletesTheOwnedTransaction() {
        when(transactionRepository.findByIdAndUser(20L, user)).thenReturn(Optional.of(transaction));

        transactionService.deleteTransaction(20L, user);

        verify(transactionRepository).delete(transaction);
    }

    private TransactionRequest request() {
        TransactionRequest request = new TransactionRequest();
        request.setAmount(new BigDecimal("42.50"));
        request.setDescription("Weekly shop");
        request.setCategoryId(10L);
        request.setType(TransactionType.EXPENSE);
        return request;
    }

    private void assertResponseMatches(TransactionResponse response, Transaction source) {
        assertEquals(source.getId(), response.getId());
        assertEquals(source.getAmount(), response.getAmount());
        assertEquals(source.getDescription(), response.getDescription());
        assertEquals(source.getTransactionDate(), response.getTransactionDate());
        assertEquals(source.getCategory().getId(), response.getCategoryId());
        assertEquals(source.getCategory().getName(), response.getCategoryName());
        assertEquals(source.getType(), response.getType());
    }
}
