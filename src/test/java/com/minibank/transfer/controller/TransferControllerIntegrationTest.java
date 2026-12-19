package com.minibank.transfer.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:minibank;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TransferControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void prepareAccounts() {
        jdbc.update("delete from transactions");
        jdbc.update("delete from accounts");
        jdbc.update("delete from clients");
        jdbc.update("insert into clients (id, name, email) values (1, 'Alex', 'alex@example.org')");
        jdbc.update("""
                insert into accounts (id, client_id, account_number, balance)
                values (1, 1, 'FROM', 100), (2, 1, 'TO', 20)
                """);
    }

    @Test
    void commitsBothBalancesAndHistory() throws Exception {
        transfer(2, "30.25").andExpect(status().isOk());

        assertBalances("69.75", "50.25");
        assertThat(jdbc.queryForList("select type from transactions order by account_id", String.class))
                .containsExactly("TRANSFER_OUT", "TRANSFER_IN");
    }

    @Test
    void rejectsInsufficientFunds() throws Exception {
        transfer(2, "100.01").andExpect(status().isConflict());

        assertNoChanges();
    }

    @Test
    void rejectsMissingRecipient() throws Exception {
        transfer(99, "10").andExpect(status().isNotFound());

        assertNoChanges();
    }

    @Test
    void rollsBackDebitWhenCreditInsertFails() throws Exception {
        // IDENTITY forces the outgoing insert before the incoming insert fails.
        jdbc.execute("alter table transactions add constraint reject_credit check (type <> 'TRANSFER_IN')");
        try {
            transfer(2, "30").andExpect(status().isConflict())
                    .andExpect(result -> assertThat(result.getResolvedException())
                            .rootCause().hasMessageContaining("REJECT_CREDIT"));
            assertNoChanges();
        } finally {
            jdbc.execute("alter table transactions drop constraint reject_credit");
        }
    }

    private ResultActions transfer(long recipientId, String amount) throws Exception {
        return mockMvc.perform(post("/transfer").contentType(APPLICATION_JSON).content("""
                {"fromAccountId":1,"toAccountId":%d,"amount":%s}
                """.formatted(recipientId, amount)));
    }

    private void assertNoChanges() {
        assertBalances("100", "20");
        assertThat(jdbc.queryForObject("select count(*) from transactions", Integer.class)).isZero();
    }

    private void assertBalances(String sender, String recipient) {
        assertThat(jdbc.queryForObject("select balance from accounts where id = 1", BigDecimal.class))
                .isEqualByComparingTo(sender);
        assertThat(jdbc.queryForObject("select balance from accounts where id = 2", BigDecimal.class))
                .isEqualByComparingTo(recipient);
    }
}
