package com.example.demo.transactions.controller;

import com.example.demo.transactions.dto.TransactionPageResponse;
import com.example.demo.transactions.service.TransactionHistoryService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionHistoryService historyService;

    public TransactionController(TransactionHistoryService historyService) {
        this.historyService = historyService;
    }

    @GetMapping
    public TransactionPageResponse getTransactions(
            @AuthenticationPrincipal String userId,
            @RequestParam(defaultValue = "0") Integer page,
            @RequestParam(defaultValue = "20") Integer size) {
        if (page < 0) {
            throw new InvalidPaginationException("page must be a non-negative integer.");
        }
        if (size < 1 || size > 100) {
            throw new InvalidPaginationException("size must be an integer between 1 and 100.");
        }
        return historyService.getPage(userId, page, size);
    }
}
