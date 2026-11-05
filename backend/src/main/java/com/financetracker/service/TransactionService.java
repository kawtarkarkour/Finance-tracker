package com.financetracker.service;

import com.financetracker.dto.request.TransactionRequest;
import com.financetracker.dto.response.TransactionResponse;
import com.financetracker.exception.CategoryNotFoundException;
import com.financetracker.exception.CategoryTypeMismatchException;
import com.financetracker.exception.TransactionNotFoundException;
import com.financetracker.model.Category;
import com.financetracker.model.Transaction;
import com.financetracker.model.TransactionType;
import com.financetracker.model.User;
import com.financetracker.repository.CategoryRepository;
import com.financetracker.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CategoryRepository categoryRepository;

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
        Category category = findCategory(request.getCategoryId(), request.getType(), user);
        Transaction transaction = Transaction.builder()
                .amount(request.getAmount())
                .description(request.getDescription())
            .transactionDate(LocalDate.now())
            .category(category)
                .type(request.getType())
                .user(user)
                .build();
        return TransactionResponse.from(transactionRepository.save(transaction));
    }

    @Transactional
    public TransactionResponse updateTransaction(Long id, TransactionRequest request, User user) {
        Transaction transaction = findOwnedTransaction(id, user);
        Category category = findCategory(request.getCategoryId(), request.getType(), user);
        transaction.setAmount(request.getAmount());
        transaction.setDescription(request.getDescription());
        transaction.setCategory(category);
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

    private Category findCategory(Long categoryId, TransactionType type, User user) {
        Category category = categoryRepository.findByIdAndUser(categoryId, user)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found"));
        if (category.getType() != type) {
            throw new CategoryTypeMismatchException("Category type must match transaction type");
        }
        return category;
    }
}