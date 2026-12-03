package com.example.demo.transactions.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TransactionPaginationValidationTest {

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"abc", "-1", "1.5"})
    void rejectsInvalidPageValues(String page) throws Exception {
        mockMvc.perform(get("/api/v1/transactions")
                        .param("page", page)
                        .header("Authorization", "Bearer alice-test-token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.message").value(org.hamcrest.Matchers.containsString("page")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "-1", "1.5", "0", "101"})
    void rejectsInvalidSizeValues(String size) throws Exception {
        mockMvc.perform(get("/api/v1/transactions")
                        .param("size", size)
                        .header("Authorization", "Bearer alice-test-token"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.error.message").value(org.hamcrest.Matchers.containsString("size")));
    }

    @Test
    void acceptsInclusivePageSizeBoundaries() throws Exception {
        mockMvc.perform(get("/api/v1/transactions")
                        .param("size", "1")
                        .header("Authorization", "Bearer alice-test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions.length()").value(1));

        mockMvc.perform(get("/api/v1/transactions")
                        .param("size", "100")
                        .header("Authorization", "Bearer alice-test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactions.length()").value(100));
    }
}
