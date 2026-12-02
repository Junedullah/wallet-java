package com.example.wallet;

import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WalletApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private UUID source;
    private UUID destination;

    @BeforeEach
    void fundAccounts() throws Exception {
        source = createAccount();
        destination = createAccount();
        mvc.perform(post("/accounts/{id}/deposits", source)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(Map.of("amountPaise", 500))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balancePaise").value(500));
    }

    @Test
    void transferCanSpendTheExactBalance() throws Exception {
        transfer(500).andExpect(status().isNoContent());

        expectBalance(source, 0);
        expectBalance(destination, 500);
    }

    @Test
    void insufficientFundsLeavesBothBalancesUnchanged() throws Exception {
        transfer(501)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INSUFFICIENT_FUNDS"));

        expectBalance(source, 500);
        expectBalance(destination, 0);
    }

    private UUID createAccount() throws Exception {
        var result = mvc.perform(post("/accounts"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.balancePaise").value(0))
                .andReturn();
        UUID id = UUID.fromString(json.readTree(result.getResponse().getContentAsString())
                .get("accountId").asText());
        header().string("Location", "/accounts/" + id).match(result);
        return id;
    }

    private ResultActions transfer(long amount) throws Exception {
        return mvc.perform(post("/transfers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(Map.of(
                        "fromAccountId", source,
                        "toAccountId", destination,
                        "amountPaise", amount))));
    }

    private void expectBalance(UUID id, int amount) throws Exception {
        mvc.perform(get("/accounts/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(id.toString()))
                .andExpect(jsonPath("$.balancePaise").value(amount));
    }
}
