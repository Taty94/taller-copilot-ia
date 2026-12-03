package com.example.demo.transactions.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void returnsDefaultPageForAuthenticatedUser() throws Exception {
        String response = mockMvc.perform(get("/api/v1/transactions")
                        .header("Authorization", "Bearer alice-test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(10000))
                .andExpect(jsonPath("$.totalPages").value(500))
                .andReturn().getResponse().getContentAsString();

        JsonNode transactions = objectMapper.readTree(response).get("transactions");
        org.junit.jupiter.api.Assertions.assertEquals(20, transactions.size());
        JsonNode first = transactions.get(0);
        org.junit.jupiter.api.Assertions.assertEquals("txn-alice-09998", first.get("publicId").asText());
        org.junit.jupiter.api.Assertions.assertFalse(first.has("userId"));
        org.junit.jupiter.api.Assertions.assertFalse(first.has("internalId"));
        org.junit.jupiter.api.Assertions.assertTrue(first.get("maskedAccount").asText().matches("[*xX•●]+[0-9]{0,4}"));
    }

    @Test
    void returnsRequestedCustomPage() throws Exception {
        mockMvc.perform(get("/api/v1/transactions")
                        .param("page", "1")
                        .param("size", "5")
                        .header("Authorization", "Bearer alice-test-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(5))
                .andExpect(jsonPath("$.transactions.length()").value(5))
                .andExpect(jsonPath("$.totalElements").value(10000))
                .andExpect(jsonPath("$.totalPages").value(2000));
    }
}
