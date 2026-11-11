package com.financetracker.repository;

import com.financetracker.model.TransactionType;

import java.math.BigDecimal;

public interface MonthlyTypeTotalProjection {
    Integer getYear();
    Integer getMonth();
    TransactionType getType();
    BigDecimal getTotal();
}
