package com.example.demo.transactions.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TransactionIsolationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void suppliedUserIdCannotChangeTheAuthenticatedOwnerScope() throws Exception {
        JsonNode aliceHistory = request("alice-test-token", null);
        JsonNode aliceHistoryWithBobId = request("alice-test-token", "user-bob");
        JsonNode bobHistory = request("bob-test-token", null);

        assertEquals(aliceHistory, aliceHistoryWithBobId);
        assertTrue(aliceHistory.get("transactions").get(0).get("publicId").asText().startsWith("txn-alice-"));
        assertTrue(bobHistory.get("transactions").get(0).get("publicId").asText().startsWith("txn-bob-"));
        assertTrue(!aliceHistory.equals(bobHistory));
    }

    private JsonNode request(String token, String userId) throws Exception {
        var request = get("/api/v1/transactions")
                .param("page", "0")
                .param("size", "10")
                .header("Authorization", "Bearer " + token);
        if (userId != null) {
            request.param("userId", userId);
        }
        String response = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response);
    }
}
