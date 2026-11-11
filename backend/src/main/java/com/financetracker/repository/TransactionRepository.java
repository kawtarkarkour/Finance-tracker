package com.financetracker.repository;

import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;
import com.financetracker.model.User;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findAllByUserOrderByTransactionDateDesc(User user);

    Optional<Transaction> findByIdAndUser(Long id, User user);

    boolean existsByCategory_IdAndUser(Long categoryId, User user);

        @Query("""
            select coalesce(sum(t.amount), 0)
            from Transaction t
            where t.user = :user
              and t.type = :type
              and t.transactionDate >= :fromDate
              and t.transactionDate < :toDate
            """)
        BigDecimal sumAmountByUserAndTypeAndDateRange(
            @Param("user") User user,
            @Param("type") TransactionType type,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

        @Query("""
            select c.id as categoryId, c.name as categoryName, sum(t.amount) as total
            from Transaction t
            join t.category c
            where t.user = :user
              and t.type = :type
              and c.type = :type
              and t.transactionDate >= :fromDate
              and t.transactionDate < :toDate
            group by c.id, c.name
            order by sum(t.amount) desc, c.name asc
            """)
        List<CategorySpendingProjection> findCategorySpendingByDateRange(
            @Param("user") User user,
            @Param("type") TransactionType type,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

        @Query("""
            select year(t.transactionDate) as year,
               month(t.transactionDate) as month,
               t.type as type,
               sum(t.amount) as total
            from Transaction t
            where t.user = :user
              and t.transactionDate >= :fromDate
              and t.transactionDate < :toDate
            group by year(t.transactionDate), month(t.transactionDate), t.type
            """)
        List<MonthlyTypeTotalProjection> findMonthlyTypeTotalsByDateRange(
            @Param("user") User user,
            @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);
}