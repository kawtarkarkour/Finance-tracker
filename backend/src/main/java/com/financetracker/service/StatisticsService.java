package com.financetracker.service;

import com.financetracker.dto.response.StatisticsResponse;
import com.financetracker.model.TransactionType;
import com.financetracker.model.User;
import com.financetracker.repository.CategorySpendingProjection;
import com.financetracker.repository.MonthlyTypeTotalProjection;
import com.financetracker.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StatisticsService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public StatisticsResponse getStatistics(User user, YearMonth selectedMonth) {
        LocalDate selectedFrom = selectedMonth.atDay(1);
        LocalDate selectedTo = selectedMonth.plusMonths(1).atDay(1);

        BigDecimal income = transactionRepository.sumAmountByUserAndTypeAndDateRange(
                user, TransactionType.INCOME, selectedFrom, selectedTo);
        BigDecimal expenses = transactionRepository.sumAmountByUserAndTypeAndDateRange(
                user, TransactionType.EXPENSE, selectedFrom, selectedTo);

        List<StatisticsResponse.CategoryTotal> categoryBreakdown = categoryTotals(
                transactionRepository.findCategorySpendingByDateRange(
                        user, TransactionType.EXPENSE, selectedFrom, selectedTo));

        YearMonth currentMonth = YearMonth.now();
        YearMonth trendStart = currentMonth.minusMonths(5);
        LocalDate trendFrom = trendStart.atDay(1);
        LocalDate trendTo = currentMonth.plusMonths(1).atDay(1);
        List<MonthlyTypeTotalProjection> groupedTotals =
                transactionRepository.findMonthlyTypeTotalsByDateRange(user, trendFrom, trendTo);
        List<StatisticsResponse.MonthlyTrend> trend = buildTrend(trendStart, groupedTotals);

        List<StatisticsResponse.CategoryTotal> topCategories = categoryTotals(
                transactionRepository.findCategorySpendingByDateRange(
                        user,
                        TransactionType.EXPENSE,
                        currentMonth.atDay(1),
                        currentMonth.plusMonths(1).atDay(1)))
                .stream()
                .limit(3)
                .toList();

        return new StatisticsResponse(
                new StatisticsResponse.MonthlySummary(
                        selectedFrom, income, expenses, income.subtract(expenses)),
                categoryBreakdown,
                trend,
                topCategories);
    }

    private List<StatisticsResponse.CategoryTotal> categoryTotals(
            List<CategorySpendingProjection> projections) {
        return projections.stream()
                .map(item -> new StatisticsResponse.CategoryTotal(
                        item.getCategoryId(), item.getCategoryName(), item.getTotal()))
                .toList();
    }

    private List<StatisticsResponse.MonthlyTrend> buildTrend(
            YearMonth start, List<MonthlyTypeTotalProjection> groupedTotals) {
        Map<YearMonth, Map<TransactionType, BigDecimal>> totalsByMonth = new HashMap<>();
        for (MonthlyTypeTotalProjection groupedTotal : groupedTotals) {
            YearMonth month = YearMonth.of(groupedTotal.getYear(), groupedTotal.getMonth());
            totalsByMonth.computeIfAbsent(month, ignored -> new EnumMap<>(TransactionType.class))
                    .put(groupedTotal.getType(), groupedTotal.getTotal());
        }

        List<StatisticsResponse.MonthlyTrend> trend = new ArrayList<>(6);
        for (int offset = 0; offset < 6; offset++) {
            YearMonth month = start.plusMonths(offset);
            Map<TransactionType, BigDecimal> totals = totalsByMonth.getOrDefault(month, Map.of());
            trend.add(new StatisticsResponse.MonthlyTrend(
                    month.atDay(1),
                    totals.getOrDefault(TransactionType.INCOME, ZERO),
                    totals.getOrDefault(TransactionType.EXPENSE, ZERO)));
        }
        return trend;
    }
}
