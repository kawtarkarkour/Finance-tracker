package com.financetracker.dto.response;

import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Value
@Builder
public class TransactionResponse {
    Long id;
    BigDecimal amount;
    String description;
    LocalDate transactionDate;

    Long categoryId;
    String categoryName;
    TransactionType categoryType;
    TransactionType type;
    LocalDateTime createdAt;

    public static TransactionResponse from(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .transactionDate(transaction.getTransactionDate())
                .categoryId(transaction.getCategory() == null ? null : transaction.getCategory().getId())
                .categoryName(transaction.getCategory() == null
                    ? null
                    : transaction.getCategory().getName())
                .categoryType(transaction.getCategory() == null
                    ? null
                    : transaction.getCategory().getType())
                .type(transaction.getType())
                .createdAt(transaction.getCreatedAt())
                .build();
    }
}