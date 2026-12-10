package com.financetracker.controller;

import com.financetracker.dto.request.CategoryRequest;
import com.financetracker.dto.response.CategoryResponse;
import com.financetracker.model.TransactionType;
import com.financetracker.model.User;
import com.financetracker.service.CategoryService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CategoryControllerTest {

    @Test
    void delegatesListAndGetByIdWithCurrentUser() {
        CategoryService service = mock(CategoryService.class);
        CategoryController controller = new CategoryController(service);
        User user = User.builder().id(1L).email("ada@example.com").build();
        CategoryResponse response = response(2L);
        when(service.getCategories(user)).thenReturn(List.of(response));
        when(service.getCategory(2L, user)).thenReturn(response);

        assertEquals(List.of(response), controller.getCategories(user));
        assertSame(response, controller.getCategory(2L, user));
        verify(service).getCategories(user);
        verify(service).getCategory(2L, user);
    }

    @Test
    void delegatesCreateUpdateAndDeleteWithCurrentUser() {
        CategoryService service = mock(CategoryService.class);
        CategoryController controller = new CategoryController(service);
        User user = User.builder().id(1L).email("ada@example.com").build();
        CategoryRequest request = new CategoryRequest();
        CategoryResponse response = response(2L);
        when(service.createCategory(request, user)).thenReturn(response);
        when(service.updateCategory(2L, request, user)).thenReturn(response);

        assertSame(response, controller.createCategory(request, user));
        assertSame(response, controller.updateCategory(2L, request, user));
        controller.deleteCategory(2L, user);

        verify(service).createCategory(request, user);
        verify(service).updateCategory(2L, request, user);
        verify(service).deleteCategory(2L, user);
    }

    private CategoryResponse response(Long id) {
        return CategoryResponse.builder()
                .id(id)
                .name("Groceries")
                .type(TransactionType.EXPENSE)
                .build();
    }
}
