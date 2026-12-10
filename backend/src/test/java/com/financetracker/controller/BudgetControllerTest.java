package com.financetracker.controller;

import com.financetracker.dto.request.BudgetRequest;
import com.financetracker.dto.response.BudgetResponse;
import com.financetracker.model.User;
import com.financetracker.service.BudgetService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BudgetControllerTest {

    @Test
    void delegatesListAndGetByIdWithCurrentUser() {
        BudgetService service = mock(BudgetService.class);
        BudgetController controller = new BudgetController(service);
        User user = User.builder().id(1L).email("ada@example.com").build();
        BudgetResponse response = response(2L);
        when(service.getBudgets(user)).thenReturn(List.of(response));
        when(service.getBudget(2L, user)).thenReturn(response);

        assertEquals(List.of(response), controller.getBudgets(user));
        assertSame(response, controller.getBudget(2L, user));
        verify(service).getBudgets(user);
        verify(service).getBudget(2L, user);
    }

    @Test
    void delegatesCreateUpdateAndDeleteWithCurrentUser() {
        BudgetService service = mock(BudgetService.class);
        BudgetController controller = new BudgetController(service);
        User user = User.builder().id(1L).email("ada@example.com").build();
        BudgetRequest request = new BudgetRequest();
        BudgetResponse response = response(2L);
        when(service.createBudget(request, user)).thenReturn(response);
        when(service.updateBudget(2L, request, user)).thenReturn(response);

        assertSame(response, controller.createBudget(request, user));
        assertSame(response, controller.updateBudget(2L, request, user));
        controller.deleteBudget(2L, user);

        verify(service).createBudget(request, user);
        verify(service).updateBudget(2L, request, user);
        verify(service).deleteBudget(2L, user);
    }

    private BudgetResponse response(Long id) {
        return BudgetResponse.builder()
                .id(id)
                .amount(new BigDecimal("400.00"))
                .month(LocalDate.of(2026, 12, 1))
                .categoryId(3L)
                .categoryName("Groceries")
                .build();
    }
}
