package com.financetracker.service;

import com.financetracker.dto.request.TransactionRequest;
import com.financetracker.dto.response.TransactionResponse;
import com.financetracker.exception.TransactionNotFoundException;
import com.financetracker.model.Transaction;
import com.financetracker.model.User;
import com.financetracker.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactions(User user) {
        return transactionRepository.findAllByUserOrderByTransactionDateDesc(user).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransaction(Long id, User user) {
        return TransactionResponse.from(findOwnedTransaction(id, user));
    }

    @Transactional
    public TransactionResponse createTransaction(TransactionRequest request, User user) {
        Transaction transaction = Transaction.builder()
                .amount(request.getAmount())
                .description(request.getDescription())
                .transactionDate(request.getTransactionDate())
                .category(request.getCategory().trim())
                .type(request.getType())
                .user(user)
                .build();
        return TransactionResponse.from(transactionRepository.save(transaction));
    }

    @Transactional
    public TransactionResponse updateTransaction(Long id, TransactionRequest request, User user) {
        Transaction transaction = findOwnedTransaction(id, user);
        transaction.setAmount(request.getAmount());
        transaction.setDescription(request.getDescription());
        transaction.setTransactionDate(request.getTransactionDate());
        transaction.setCategory(request.getCategory().trim());
        transaction.setType(request.getType());
        return TransactionResponse.from(transactionRepository.save(transaction));
    }

    @Transactional
    public void deleteTransaction(Long id, User user) {
        transactionRepository.delete(findOwnedTransaction(id, user));
    }

    private Transaction findOwnedTransaction(Long id, User user) {
        return transactionRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new TransactionNotFoundException("Transaction not found"));
    }
}