package com.example.demo.transactions.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TransactionPaginationPerformanceTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void atLeast95PercentOf100FullPageRequestsCompleteWithinTwoSeconds() throws Exception {
        ArrayList<Long> elapsedMillis = new ArrayList<>();

        for (int page = 0; page < 100; page++) {
            long start = System.nanoTime();
            mockMvc.perform(get("/api/v1/transactions")
                            .param("page", Integer.toString(page))
                            .param("size", "100")
                            .header("Authorization", "Bearer alice-test-token"))
                    .andExpect(status().isOk());
            elapsedMillis.add((System.nanoTime() - start) / 1_000_000);
        }

        Collections.sort(elapsedMillis);
        long p95Millis = elapsedMillis.get(94);
        System.out.printf("Transaction pagination performance: 100 requests, 10,000 seeded rows, p95=%d ms%n",
                p95Millis);
        assertTrue(p95Millis < 2_000, "p95 response time was " + p95Millis + " ms");
    }
}
