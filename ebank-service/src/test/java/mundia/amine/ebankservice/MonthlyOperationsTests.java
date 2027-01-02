package mundia.amine.ebankservice;

import mundia.amine.ebankservice.dto.OperationRequest;
import mundia.amine.ebankservice.entities.BankAccount;
import mundia.amine.ebankservice.entities.OperationType;
import mundia.amine.ebankservice.repository.BankAccountRepository;
import mundia.amine.ebankservice.repository.OperationRepository;
import mundia.amine.ebankservice.service.OperationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MonthlyOperationsTests {

    /** Jeton de test d'un conseiller (partie 4 : toutes les API exigent un jeton Keycloak). */
    private static final org.springframework.test.web.servlet.request.RequestPostProcessor ADVISOR =
            org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt()
                    .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_CONSEILLER"));

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BankAccountRepository accounts;

    @Autowired
    private OperationRepository operations;

    @Autowired
    private OperationService operationService;

    @BeforeEach
    void setUp() {
        operations.deleteAll();
        accounts.deleteAll();

        accounts.save(BankAccount.builder()
                .id("acc-1").customerId(1L).type("Current Account")
                .balance(BigDecimal.valueOf(1000)).createdAt(new Date()).build());
        accounts.save(BankAccount.builder()
                .id("acc-2").customerId(2L).type("Saving Account")
                .balance(BigDecimal.valueOf(500)).createdAt(new Date()).build());

        // Operations in 2026-12 for acc-1 only (chronological order)
        operationService.saveOperation("acc-1",
                new OperationRequest(OperationType.CREDIT, BigDecimal.valueOf(400), "Salaire"),
                Instant.parse("2026-12-05T10:00:00Z"));
        operationService.saveOperation("acc-1",
                new OperationRequest(OperationType.DEBIT, BigDecimal.valueOf(150), "Courses"),
                Instant.parse("2026-12-20T14:30:00Z"));

        // Operation in 2026-11 for acc-2 (must NOT appear in 2026-12)
        operationService.saveOperation("acc-2",
                new OperationRequest(OperationType.CREDIT, BigDecimal.valueOf(200), "Dépôt nov"),
                Instant.parse("2026-11-15T09:00:00Z"));
    }

    @Test
    void returnsOnlyAccountsWithOperationsInRequestedMonthOrderedChronologically() throws Exception {
        mockMvc.perform(get("/accounts/monthly-operations").param("month", "2026-12").with(ADVISOR))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].accountId").value("acc-1"))
                .andExpect(jsonPath("$[0].customerId").value(1))
                .andExpect(jsonPath("$[0].operations.length()").value(2))
                .andExpect(jsonPath("$[0].operations[0].description").value("Salaire"))
                .andExpect(jsonPath("$[0].operations[1].description").value("Courses"));
    }

    @Test
    void rejectsInvalidMonthFormatWithBadRequest() throws Exception {
        mockMvc.perform(get("/accounts/monthly-operations").param("month", "2026-13").with(ADVISOR))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Mois invalide, format attendu : AAAA-MM"));
    }
}
