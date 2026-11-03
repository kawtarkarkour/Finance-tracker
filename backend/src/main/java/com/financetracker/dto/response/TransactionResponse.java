package com.financetracker.dto.response;

import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDate;

@Value
@Builder
public class TransactionResponse {
    Long id;
    BigDecimal amount;
    String description;
    LocalDate transactionDate;
    String category;
    TransactionType type;

    public static TransactionResponse from(Transaction transaction) {
        return TransactionResponse.builder()
                .id(transaction.getId())
                .amount(transaction.getAmount())
                .description(transaction.getDescription())
                .transactionDate(transaction.getTransactionDate())
                .category(transaction.getCategory())
                .type(transaction.getType())
                .build();
    }
}