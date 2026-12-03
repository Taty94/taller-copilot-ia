package com.example.demo.transactions.service;

import com.example.demo.transactions.domain.Transaction;
import com.example.demo.transactions.dto.TransactionPageResponse;
import com.example.demo.transactions.repository.InMemoryTransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionHistoryServiceTest {

    @Mock
    private InMemoryTransactionRepository repository;

    @InjectMocks
    private TransactionHistoryService service;

    @Test
    void returnsRequestedSliceAndTotalsForCustomPage() {
        List<Transaction> history = List.of(
                transaction("tx-1", "2025-01-03T00:00:00Z"),
                transaction("tx-2", "2025-01-02T00:00:00Z"),
                transaction("tx-3", "2025-01-01T00:00:00Z"));
        when(repository.findByUserId("alice")).thenReturn(history);

        TransactionPageResponse response = service.getPage("alice", 1, 2);

        assertEquals(1, response.page());
        assertEquals(2, response.size());
        assertEquals(3L, response.totalElements());
        assertEquals(2, response.totalPages());
        assertEquals(List.of("tx-3"), response.transactions().stream()
                .map(item -> item.publicId()).toList());
        verify(repository).findByUserId("alice");
    }

    @Test
    void preservesStablePublicIdOrderForEqualTimestamps() {
        Instant timestamp = Instant.parse("2025-01-01T00:00:00Z");
        when(repository.findByUserId("alice")).thenReturn(List.of(
                transaction("tx-a", timestamp),
                transaction("tx-b", timestamp)));

        TransactionPageResponse response = service.getPage("alice", 0, 20);

        assertEquals(List.of("tx-a", "tx-b"), response.transactions().stream()
                .map(item -> item.publicId()).toList());
        assertEquals(1, response.totalPages());
    }

    private static Transaction transaction(String publicId, String timestamp) {
        return transaction(publicId, Instant.parse(timestamp));
    }

    private static Transaction transaction(String publicId, Instant timestamp) {
        return new Transaction(publicId, timestamp, new BigDecimal("12.34"), "USD",
                Transaction.Type.DEBIT, "Demo purchase", Transaction.Status.COMPLETED, "****1234");
    }
}
