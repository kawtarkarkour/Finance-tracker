package com.financetracker.controller;

import com.financetracker.dto.request.TransactionRequest;
import com.financetracker.dto.response.TransactionResponse;
import com.financetracker.model.TransactionType;
import com.financetracker.model.User;
import com.financetracker.service.TransactionService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransactionControllerTest {

    @Test
    void delegatesListAndGetByIdWithCurrentUser() {
        TransactionService service = mock(TransactionService.class);
        TransactionController controller = new TransactionController(service);
        User user = User.builder().id(1L).email("ada@example.com").build();
        TransactionResponse response = response(2L);
        when(service.getTransactions(user)).thenReturn(List.of(response));
        when(service.getTransaction(2L, user)).thenReturn(response);

        assertEquals(List.of(response), controller.getTransactions(user));
        assertSame(response, controller.getTransaction(2L, user));
        verify(service).getTransactions(user);
        verify(service).getTransaction(2L, user);
    }

    @Test
    void delegatesCreateUpdateAndDeleteWithCurrentUser() {
        TransactionService service = mock(TransactionService.class);
        TransactionController controller = new TransactionController(service);
        User user = User.builder().id(1L).email("ada@example.com").build();
        TransactionRequest request = new TransactionRequest();
        TransactionResponse response = response(2L);
        when(service.createTransaction(request, user)).thenReturn(response);
        when(service.updateTransaction(2L, request, user)).thenReturn(response);

        assertSame(response, controller.createTransaction(request, user));
        assertSame(response, controller.updateTransaction(2L, request, user));
        controller.deleteTransaction(2L, user);

        verify(service).createTransaction(request, user);
        verify(service).updateTransaction(2L, request, user);
        verify(service).deleteTransaction(2L, user);
    }

    private TransactionResponse response(Long id) {
        return TransactionResponse.builder()
                .id(id)
                .amount(new BigDecimal("10.00"))
                .description("Lunch")
                .transactionDate(LocalDate.of(2026, 12, 9))
                .categoryId(3L)
                .categoryName("Food")
                .categoryType(TransactionType.EXPENSE)
                .type(TransactionType.EXPENSE)
                .build();
    }
}
