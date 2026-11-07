package com.financetracker.repository;

import com.financetracker.model.Budget;
import com.financetracker.model.Category;
import com.financetracker.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BudgetRepository extends JpaRepository<Budget, Long> {

    List<Budget> findAllByUserOrderByMonthDescCategory_NameAsc(User user);

    Optional<Budget> findByIdAndUser(Long id, User user);

    boolean existsByUserAndCategoryAndMonth(User user, Category category, LocalDate month);

    boolean existsByUserAndCategoryAndMonthAndIdNot(
            User user, Category category, LocalDate month, Long id);

    boolean existsByCategory_IdAndUser(Long categoryId, User user);
}
