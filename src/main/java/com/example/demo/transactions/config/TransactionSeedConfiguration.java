package com.example.demo.transactions.config;

import com.example.demo.transactions.domain.Transaction;
import com.example.demo.transactions.repository.InMemoryTransactionRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Configuration
public class TransactionSeedConfiguration {

    private static final Instant ALICE_HISTORY_START = Instant.parse("2025-01-01T00:00:00Z");

    @Bean
    public ApplicationRunner seedTransactions(InMemoryTransactionRepository repository) {
        return args -> repository.initialize(Map.of(
                "user-alice", aliceTransactions(),
                "user-bob", List.of(
                        transaction("txn-bob-001", "2025-01-05T12:00:00Z", "8.75",
                                Transaction.Type.DEBIT, Transaction.Status.COMPLETED, "****8821"),
                        transaction("txn-bob-002", "2025-01-03T09:30:00Z", "42.00",
                                Transaction.Type.CREDIT, Transaction.Status.PENDING, "****8821"),
                        transaction("txn-bob-003", "2025-01-02T18:15:00Z", "19.99",
                                Transaction.Type.DEBIT, Transaction.Status.REJECTED, "****8821")),
                "user-empty", List.of(),
                "user-restricted", List.of(
                        transaction("txn-restricted-001", "2025-01-04T10:00:00Z", "5.00",
                                Transaction.Type.DEBIT, Transaction.Status.COMPLETED, "****4412"))));
    }

    private static List<Transaction> aliceTransactions() {
        return IntStream.range(0, 10_000)
                .mapToObj(index -> {
                    int timestampIndex = index == 9_999 ? 9_998 : index;
                    return new Transaction(
                            "txn-alice-%05d".formatted(index),
                            ALICE_HISTORY_START.plusSeconds(timestampIndex),
                            BigDecimal.valueOf(index + 1L, 2),
                            "USD",
                            index % 2 == 0 ? Transaction.Type.DEBIT : Transaction.Type.CREDIT,
                            "Demo transaction " + (index + 1),
                            Transaction.Status.values()[index % Transaction.Status.values().length],
                            index % 2 == 0 ? "****1234" : "****5678");
                })
                .toList();
    }

    private static Transaction transaction(
            String publicId,
            String timestamp,
            String amount,
            Transaction.Type type,
            Transaction.Status status,
            String maskedAccount) {
        return new Transaction(publicId, Instant.parse(timestamp), new BigDecimal(amount), "USD",
                type, "Demo transaction", status, maskedAccount);
    }
}
