package mundia.amine.ebankservice;

import mundia.amine.ebankservice.entities.BankAccount;
import mundia.amine.ebankservice.feign.CustomerRestClient;
import mundia.amine.ebankservice.model.Customer;
import mundia.amine.ebankservice.repository.BankAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Partie 4 : un client n'accede qu'a ses propres comptes, le conseiller a tous. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountAccessTests {

    @Autowired MockMvc mockMvc;
    @Autowired BankAccountRepository accounts;
    @MockitoBean CustomerRestClient customerRestClient;

    String client1Account;

    @BeforeEach
    void setUp() {
        accounts.deleteAll();
        client1Account = accounts.save(BankAccount.builder().id(UUID.randomUUID().toString())
                .balance(new BigDecimal("500.00")).type("CURRENT").customerId(1L).build()).getId();
        accounts.save(BankAccount.builder().id(UUID.randomUUID().toString())
                .balance(new BigDecimal("900.00")).type("SAVING").customerId(2L).build());
        when(customerRestClient.getCustomerById(anyLong()))
                .thenAnswer(call -> new Customer(call.getArgument(0), "Client", null));
    }

    private static RequestPostProcessor client(long customerId) {
        return jwt().jwt(j -> j.claim("customerId", customerId)).authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    private static RequestPostProcessor advisor() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"));
    }

    @Test
    void withoutTokenEverythingIsRefused() throws Exception {
        mockMvc.perform(get("/accounts")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/accounts/" + client1Account + "/operations")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientSeesOnlyHisAccounts() throws Exception {
        mockMvc.perform(get("/accounts").with(client(1))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].customerId").value(1));
        mockMvc.perform(get("/accounts").with(advisor())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void clientCannotReadOrDebitAnotherClientsAccount() throws Exception {
        mockMvc.perform(get("/accounts/" + client1Account).with(client(2))).andExpect(status().isForbidden());
        mockMvc.perform(get("/accounts/" + client1Account + "/operations").with(client(2))).andExpect(status().isForbidden());
        mockMvc.perform(post("/accounts/" + client1Account + "/operations").with(client(2))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"type\":\"DEBIT\",\"amount\":10}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/accounts/" + client1Account + "/operations").with(client(1))).andExpect(status().isOk());
    }

    @Test
    void onlyAdvisorOrBotCanReadAllMonthlyOperations() throws Exception {
        mockMvc.perform(get("/accounts/monthly-operations").param("month", "2026-12").with(client(1)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/accounts/monthly-operations").param("month", "2026-12").with(advisor()))
                .andExpect(status().isOk());
    }
}
