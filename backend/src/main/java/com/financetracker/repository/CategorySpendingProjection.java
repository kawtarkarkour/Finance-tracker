package com.financetracker.repository;

import java.math.BigDecimal;

public interface CategorySpendingProjection {
    Long getCategoryId();
    String getCategoryName();
    BigDecimal getTotal();
}
