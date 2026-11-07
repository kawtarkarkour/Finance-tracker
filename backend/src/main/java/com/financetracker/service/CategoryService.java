package com.financetracker.service;

import com.financetracker.dto.request.CategoryRequest;
import com.financetracker.dto.response.CategoryResponse;
import com.financetracker.exception.CategoryNotFoundException;
import com.financetracker.exception.CategoryInUseException;
import com.financetracker.exception.DuplicateCategoryException;
import com.financetracker.model.Category;
import com.financetracker.model.User;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.repository.BudgetRepository;
import com.financetracker.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final BudgetRepository budgetRepository;
    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories(User user) {
        return categoryRepository.findAllByUserOrderByTypeAscNameAsc(user).stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategory(Long id, User user) {
        return CategoryResponse.from(findOwnedCategory(id, user));
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request, User user) {
        String name = request.getName().trim();
        ensureUniqueName(name, request, user, null);

        Category category = Category.builder()
                .name(name)
                .type(request.getType())
                .user(user)
                .build();
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request, User user) {
        Category category = findOwnedCategory(id, user);
        String name = request.getName().trim();
        ensureUniqueName(name, request, user, id);

        category.setName(name);
        category.setType(request.getType());
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional
    public void deleteCategory(Long id, User user) {
        Category category = findOwnedCategory(id, user);
        if (transactionRepository.existsByCategory_IdAndUser(id, user)
                || budgetRepository.existsByCategory_IdAndUser(id, user)) {
            throw new CategoryInUseException("Category is used by one or more transactions or budgets");
        }
        categoryRepository.delete(category);
    }

    private Category findOwnedCategory(Long id, User user) {
        return categoryRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found"));
    }

    private void ensureUniqueName(String name, CategoryRequest request, User user, Long excludedId) {
        boolean exists = excludedId == null
                ? categoryRepository.existsByUserAndNameIgnoreCaseAndType(user, name, request.getType())
                : categoryRepository.existsByUserAndNameIgnoreCaseAndTypeAndIdNot(
                        user, name, request.getType(), excludedId);
        if (exists) {
            throw new DuplicateCategoryException(
                    "A category with this name and type already exists");
        }
    }
}
