package mundia.amine.relevesservice;

import mundia.amine.relevesservice.dto.AccountMonthlyOperationsDto;
import mundia.amine.relevesservice.dto.CustomerDto;
import mundia.amine.relevesservice.dto.OperationDto;
import mundia.amine.relevesservice.entities.MonthlyStatement;
import mundia.amine.relevesservice.feign.CustomerRestClient;
import mundia.amine.relevesservice.feign.EbankRestClient;
import mundia.amine.relevesservice.repository.MonthlyStatementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RelevesServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MonthlyStatementRepository statements;

    @MockitoBean
    private EbankRestClient ebankRestClient;

    @MockitoBean
    private CustomerRestClient customerRestClient;

    @BeforeEach
    void setUp() {
        statements.deleteAll();

        when(customerRestClient.getCustomerById(1L))
                .thenReturn(new CustomerDto(1L, "Amine EL BOUKBIRI", "amine@ebank.ma"));
        when(customerRestClient.getCustomerById(2L))
                .thenReturn(new CustomerDto(2L, "Adam BENALI", "adam@ebank.ma"));

        when(ebankRestClient.getMonthlyOperations("2026-12")).thenReturn(List.of(
                new AccountMonthlyOperationsDto(
                        "acc-client-1", 1L, "Current Account", new BigDecimal("5750.00"),
                        List.of(
                                new OperationDto(1L, "acc-client-1", "CREDIT",
                                        new BigDecimal("1000.00"), new BigDecimal("6000.00"),
                                        "Virement reçu", Instant.parse("2026-12-05T10:00:00Z")),
                                new OperationDto(2L, "acc-client-1", "DEBIT",
                                        new BigDecimal("250.00"), new BigDecimal("5750.00"),
                                        "Paiement par carte", Instant.parse("2026-12-18T12:00:00Z"))
                        )
                ),
                new AccountMonthlyOperationsDto(
                        "acc-client-2", 2L, "Saving Account", new BigDecimal("12000.00"),
                        List.of(
                                new OperationDto(3L, "acc-client-2", "CREDIT",
                                        new BigDecimal("2000.00"), new BigDecimal("12000.00"),
                                        "Prime", Instant.parse("2026-12-10T08:00:00Z"))
                        )
                )
        ));
    }

    @Test
    void batchComputesAccurateTotalsAndRerunCreatesNoDuplicates() throws Exception {
        // First run
        mockMvc.perform(post("/statements/generate").param("month", "2026-12")
                        .header("X-Demo-Role", "CONSEILLER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-12"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.statementsCount").value(2));

        MonthlyStatement s1 = statements.findByAccountIdAndStatementMonth("acc-client-1", "2026-12").orElseThrow();
        assertThat(s1.getOpeningBalance()).isEqualByComparingTo("5000.00");
        assertThat(s1.getTotalCredits()).isEqualByComparingTo("1000.00");
        assertThat(s1.getTotalDebits()).isEqualByComparingTo("250.00");
        assertThat(s1.getClosingBalance()).isEqualByComparingTo("5750.00");
        assertThat(s1.getOperationCount()).isEqualTo(2);
        assertThat(s1.getCustomerName()).isEqualTo("Amine EL BOUKBIRI");
        assertThat(s1.getLines()).hasSize(2);

        // Re-run with an extra operation on acc-client-1 -> still 2 rows total, updated totals
        when(ebankRestClient.getMonthlyOperations("2026-12")).thenReturn(List.of(
                new AccountMonthlyOperationsDto(
                        "acc-client-1", 1L, "Current Account", new BigDecimal("5650.00"),
                        List.of(
                                new OperationDto(1L, "acc-client-1", "CREDIT",
                                        new BigDecimal("1000.00"), new BigDecimal("6000.00"),
                                        "Virement reçu", Instant.parse("2026-12-05T10:00:00Z")),
                                new OperationDto(2L, "acc-client-1", "DEBIT",
                                        new BigDecimal("250.00"), new BigDecimal("5750.00"),
                                        "Paiement par carte", Instant.parse("2026-12-18T12:00:00Z")),
                                new OperationDto(4L, "acc-client-1", "DEBIT",
                                        new BigDecimal("100.00"), new BigDecimal("5650.00"),
                                        "Retrait GAB", Instant.parse("2026-12-28T16:00:00Z"))
                        )
                ),
                new AccountMonthlyOperationsDto(
                        "acc-client-2", 2L, "Saving Account", new BigDecimal("12000.00"),
                        List.of(
                                new OperationDto(3L, "acc-client-2", "CREDIT",
                                        new BigDecimal("2000.00"), new BigDecimal("12000.00"),
                                        "Prime", Instant.parse("2026-12-10T08:00:00Z"))
                        )
                )
        ));

        mockMvc.perform(post("/statements/generate").param("month", "2026-12")
                        .header("X-Demo-Role", "CONSEILLER"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.statementsCount").value(2));

        assertThat(statements.count()).isEqualTo(2);
        MonthlyStatement updated = statements.findByAccountIdAndStatementMonth("acc-client-1", "2026-12").orElseThrow();
        assertThat(updated.getTotalDebits()).isEqualByComparingTo("350.00");
        assertThat(updated.getClosingBalance()).isEqualByComparingTo("5650.00");
        assertThat(updated.getOperationCount()).isEqualTo(3);
        assertThat(updated.getLines()).hasSize(3);
    }

    @Test
    void enforcesServerSideAccessControlAndServesValidPdf() throws Exception {
        mockMvc.perform(post("/statements/generate").param("month", "2026-12")
                        .header("X-Demo-Role", "CONSEILLER"))
                .andExpect(status().isOk());

        Long client1StatementId = statements.findByAccountIdAndStatementMonth("acc-client-1", "2026-12")
                .orElseThrow().getId();

        // Unauthenticated -> 401
        mockMvc.perform(get("/statements"))
                .andExpect(status().isUnauthorized());

        // Client cannot launch batch job -> 403
        mockMvc.perform(post("/statements/generate").param("month", "2026-12")
                        .header("X-Demo-Role", "CLIENT")
                        .header("X-Demo-Customer-Id", "1"))
                .andExpect(status().isForbidden());

        // Client 1 only sees their own statement
        mockMvc.perform(get("/statements")
                        .header("X-Demo-Role", "CLIENT")
                        .header("X-Demo-Customer-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].accountId").value("acc-client-1"));

        // Client 2 cannot view or download Client 1's statement -> 403
        mockMvc.perform(get("/statements/" + client1StatementId)
                        .header("X-Demo-Role", "CLIENT")
                        .header("X-Demo-Customer-Id", "2"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/statements/" + client1StatementId + "/pdf")
                        .header("X-Demo-Role", "CLIENT")
                        .header("X-Demo-Customer-Id", "2"))
                .andExpect(status().isForbidden());

        // Client 1 downloads valid PDF
        MvcResult pdfResult = mockMvc.perform(get("/statements/" + client1StatementId + "/pdf")
                        .header("X-Demo-Role", "CLIENT")
                        .header("X-Demo-Customer-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn();
        String pdfHeader = new String(pdfResult.getResponse().getContentAsByteArray(), 0, 5, StandardCharsets.US_ASCII);
        assertThat(pdfHeader).isEqualTo("%PDF-");

        // Invalid month -> 400
        mockMvc.perform(post("/statements/generate").param("month", "bad-month")
                        .header("X-Demo-Role", "CONSEILLER"))
                .andExpect(status().isBadRequest());
    }
}
