package com.example.demo.transactions.repository;

import com.example.demo.transactions.domain.Transaction;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InMemoryTransactionRepositoryTest {

    @Test
    void looksUpOnlyTheRequestedUserAndReturnsAnImmutableSnapshot() {
        Transaction aliceNewest = transaction("alice-new", "2025-01-02T00:00:00Z");
        Transaction aliceOldest = transaction("alice-old", "2025-01-01T00:00:00Z");
        Transaction bob = transaction("bob-only", "2025-01-03T00:00:00Z");
        InMemoryTransactionRepository repository = new InMemoryTransactionRepository();

        repository.initialize(Map.of(
                "alice", List.of(aliceOldest, aliceNewest),
                "bob", List.of(bob)));

        assertEquals(List.of(aliceNewest, aliceOldest), repository.findByUserId("alice"));
        assertEquals(List.of(bob), repository.findByUserId("bob"));
        assertEquals(List.of(), repository.findByUserId("unknown"));
        assertThrows(UnsupportedOperationException.class,
                () -> repository.findByUserId("alice").add(bob));
    }

    @Test
    void sortsEqualTimestampsByPublicIdAscending() {
        Instant timestamp = Instant.parse("2025-01-01T00:00:00Z");
        Transaction laterId = transaction("tx-b", timestamp);
        Transaction earlierId = transaction("tx-a", timestamp);
        InMemoryTransactionRepository repository = new InMemoryTransactionRepository();

        repository.initialize(Map.of("alice", List.of(laterId, earlierId)));

        assertEquals(List.of(earlierId, laterId), repository.findByUserId("alice"));
    }

    private static Transaction transaction(String publicId, String timestamp) {
        return transaction(publicId, Instant.parse(timestamp));
    }

    private static Transaction transaction(String publicId, Instant timestamp) {
        return new Transaction(publicId, timestamp, new BigDecimal("1.00"), "USD",
                Transaction.Type.CREDIT, "Demo", Transaction.Status.PENDING, "****1234");
    }
}
