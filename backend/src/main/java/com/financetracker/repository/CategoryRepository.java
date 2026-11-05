package com.financetracker.repository;

import com.financetracker.model.Category;
import com.financetracker.model.TransactionType;
import com.financetracker.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findAllByUserOrderByTypeAscNameAsc(User user);

    Optional<Category> findByIdAndUser(Long id, User user);

    boolean existsByUserAndNameIgnoreCaseAndType(User user, String name, TransactionType type);

    boolean existsByUserAndNameIgnoreCaseAndTypeAndIdNot(
            User user, String name, TransactionType type, Long id);

    boolean existsByIdAndUser(Long id, User user);
}
