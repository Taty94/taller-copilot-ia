package com.example.demo.transactions.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TransactionEmptyPageTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void outOfRangePageIsEmptyAndRetainsActualTotals() throws Exception {
        mockMvc.perform(get("/api/v1/transactions")
                        .param("page", "999")
                        .param("size", "20")
                        .header("Authorization", "Bearer alice-test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions").isEmpty())
                .andExpect(jsonPath("$.page").value(999))
                .andExpect(jsonPath("$.totalElements").value(10000))
                .andExpect(jsonPath("$.totalPages").value(500));
    }

    @Test
    void emptyUserHistoryIsSuccessfulWithZeroTotals() throws Exception {
        mockMvc.perform(get("/api/v1/transactions")
                        .header("Authorization", "Bearer empty-test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));
    }
}
