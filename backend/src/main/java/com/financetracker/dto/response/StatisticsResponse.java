package com.financetracker.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record StatisticsResponse(
        MonthlySummary monthlySummary,
        List<CategoryTotal> categoryBreakdown,
        List<MonthlyTrend> monthlyTrend,
        List<CategoryTotal> topSpendingCategories) {

    public record MonthlySummary(
            LocalDate month,
            BigDecimal totalIncome,
            BigDecimal totalExpenses,
            BigDecimal netBalance) {
    }

    public record CategoryTotal(
            Long categoryId,
            String categoryName,
            BigDecimal total) {
    }

    public record MonthlyTrend(
            LocalDate month,
            BigDecimal totalIncome,
            BigDecimal totalExpenses) {
    }
}
