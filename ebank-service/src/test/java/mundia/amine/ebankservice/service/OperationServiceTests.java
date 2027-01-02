package mundia.amine.ebankservice.service;

import mundia.amine.ebankservice.dto.OperationRequest;
import mundia.amine.ebankservice.entities.BankAccount;
import mundia.amine.ebankservice.entities.Operation;
import mundia.amine.ebankservice.entities.OperationType;
import mundia.amine.ebankservice.repository.BankAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OperationServiceTests {

    /** Jeton de test d'un conseiller (partie 4 : toutes les API exigent un jeton Keycloak). */
    private static final org.springframework.test.web.servlet.request.RequestPostProcessor ADVISOR =
            org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt()
                    .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_CONSEILLER"));

    @Autowired OperationService operationService;
    @Autowired BankAccountRepository bankAccountRepository;
    @Autowired MockMvc mockMvc;
    String accountId;

    @BeforeEach
    void createAccount() {
        accountId = bankAccountRepository.save(BankAccount.builder()
                .id(UUID.randomUUID().toString()).balance(new BigDecimal("100.00")).customerId(1L).build()).getId();
    }

    private BigDecimal balance() {
        return bankAccountRepository.findById(accountId).orElseThrow().getBalance();
    }

    private void post(String json, int expectedStatus) throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .post("/accounts/{id}/operations", accountId)
                        .contentType(MediaType.APPLICATION_JSON).content(json).with(ADVISOR))
                .andExpect(status().is(expectedStatus));
    }

    @Test
    void creditAndDebitUpdateTheBalance() {
        operationService.saveOperation(accountId,
                new OperationRequest(OperationType.CREDIT, new BigDecimal("50.25"), null), Instant.now());
        Operation debit = operationService.saveOperation(accountId,
                new OperationRequest(OperationType.DEBIT, new BigDecimal("150.25"), null), Instant.now());

        assertThat(debit.getBalanceAfter()).isEqualByComparingTo("0");
        assertThat(balance()).isEqualByComparingTo("0");
        assertThat(operationService.getOperations(accountId)).hasSize(2);
    }

    @Test
    void refusedOperationsChangeNothing() throws Exception {
        post("{\"type\":\"DEBIT\",\"amount\":100.01}", 409);
        post("{\"type\":\"CREDIT\",\"amount\":-5}", 400);
        post("{\"type\":\"CREDIT\",\"amount\":1.234}", 400);
        post("{\"amount\":10}", 400);

        assertThat(balance()).isEqualByComparingTo("100");
        assertThat(operationService.getOperations(accountId)).isEmpty();
    }

    @Test
    void unknownAccountReturns404() throws Exception {
        mockMvc.perform(get("/accounts/inconnu/operations").with(ADVISOR)).andExpect(status().isNotFound());
    }

    @Test
    void simultaneousOperationsKeepTheRightBalance() {
        CompletableFuture<?>[] credits = IntStream.range(0, 20)
                .mapToObj(i -> CompletableFuture.runAsync(() -> operationService.saveOperation(accountId,
                        new OperationRequest(OperationType.CREDIT, BigDecimal.TEN, null), Instant.now())))
                .toArray(CompletableFuture[]::new);
        CompletableFuture.allOf(credits).join();

        assertThat(balance()).isEqualByComparingTo("300");
    }
}
