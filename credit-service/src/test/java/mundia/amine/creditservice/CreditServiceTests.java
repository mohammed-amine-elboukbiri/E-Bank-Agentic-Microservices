package mundia.amine.creditservice;

import mundia.amine.creditservice.entities.*;
import mundia.amine.creditservice.feign.CustomerRestClient;
import mundia.amine.creditservice.mcp.CreditMcpTools;
import mundia.amine.creditservice.model.Customer;
import mundia.amine.creditservice.repository.*;
import mundia.amine.creditservice.service.TelegramLinkService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.mcp.annotation.McpMeta;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CreditServiceTests {

    private static final BigDecimal AMOUNT = new BigDecimal("50000");

    @Autowired MockMvc mockMvc;
    @Autowired CreditRequestRepository requests;
    @Autowired TelegramLinkRepository links;
    @Autowired TelegramLinkService linkService;
    @Autowired CreditMcpTools tools;
    @MockitoBean CustomerRestClient customerRestClient;

    @BeforeEach
    void reset() {
        requests.deleteAll();
        links.deleteAll();
        when(customerRestClient.getCustomerById(anyLong()))
                .thenAnswer(call -> new Customer(call.getArgument(0), "Client", null));
    }

    private ResultActions call(MockHttpServletRequestBuilder request, String role, Long customerId, String json)
            throws Exception {
        if ("CONSEILLER".equals(role)) request.with(TestJwt.advisor());
        if ("CLIENT".equals(role)) request.with(TestJwt.client(customerId));
        if (json != null) request.contentType(MediaType.APPLICATION_JSON).content(json);
        return mockMvc.perform(request);
    }

    private CreditRequest save(Long customerId, String createdAt) {
        return requests.save(CreditRequest.create(customerId, AMOUNT, 24, Channel.ANGULAR, Instant.parse(createdAt)));
    }

    private McpMeta telegram(String chatId) {
        return new McpMeta(Map.of(CreditMcpTools.CHAT_ID, chatId));
    }

    @Test
    void clientSubmitsARequest() throws Exception {
        call(post("/credit-requests"), "CLIENT", 1L, "{\"amount\":50000,\"durationMonths\":24}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").isNotEmpty())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.channel").value("ANGULAR"));
        assertThat(requests.findByCustomerIdOrderByCreatedAtDescIdDesc(1L)).hasSize(1);
    }

    @Test
    void invalidRequestsAreNotSaved() throws Exception {
        for (String json : new String[]{"{}", "{\"amount\":999,\"durationMonths\":24}",
                "{\"amount\":5000.123,\"durationMonths\":24}", "{\"amount\":5000,\"durationMonths\":5}"}) {
            call(post("/credit-requests"), "CLIENT", 1L, json)
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").isNotEmpty());
        }
        assertThat(requests.count()).isZero();
    }

    @Test
    void rightsAreCheckedByTheServer() throws Exception {
        String reference = save(1L, "2026-12-10T10:00:00Z").getReference();
        String decision = "{\"accepted\":true,\"reason\":\"ok\"}";

        call(get("/credit-requests"), null, null, null).andExpect(status().isUnauthorized());
        // Jeton valide mais compte client sans numero client dans Keycloak
        call(get("/credit-requests"), "CLIENT", null, null).andExpect(status().isForbidden());
        // Partie 4 : les anciens en-tetes de demonstration ne donnent plus aucun acces
        mockMvc.perform(get("/credit-requests").header("X-Demo-Role", "CONSEILLER")).andExpect(status().isUnauthorized());
        call(get("/credit-requests/" + reference), "CLIENT", 1L, null).andExpect(status().isOk());
        call(get("/credit-requests/" + reference), "CLIENT", 2L, null).andExpect(status().isForbidden());
        call(get("/credit-requests"), "CLIENT", 2L, null).andExpect(jsonPath("$.length()").value(0));
        call(get("/credit-requests/stats"), "CLIENT", 1L, null).andExpect(status().isForbidden());
        call(post("/credit-requests/" + reference + "/decision"), "CLIENT", 1L, decision)
                .andExpect(status().isForbidden());
        call(post("/credit-requests"), "CONSEILLER", null, "{\"amount\":50000,\"durationMonths\":24}")
                .andExpect(status().isForbidden());
        call(get("/credit-requests"), "CONSEILLER", null, null).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void aDecisionNeedsAReasonAndIsFinal() throws Exception {
        String url = "/credit-requests/" + save(1L, "2026-12-10T10:00:00Z").getReference() + "/decision";

        call(post(url), "CONSEILLER", null, "{\"accepted\":false,\"reason\":\" \"}").andExpect(status().isBadRequest());
        call(post(url), "CONSEILLER", null, "{\"accepted\":false,\"reason\":\"Revenus insuffisants\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
        call(post(url), "CONSEILLER", null, "{\"accepted\":true,\"reason\":\"Finalement oui\"}")
                .andExpect(status().isConflict());
        assertThat(requests.findAll().getFirst().getDecisionReason()).isEqualTo("Revenus insuffisants");
    }

    @Test
    void statsFollowTheSubmissionPeriod() throws Exception {
        save(1L, "2026-12-10T10:00:00Z");
        for (int hours : new int[]{2, 4}) {
            CreditRequest request = save(2L, "2026-12-31T10:00:00Z");
            request.decide(hours == 2 ? RequestStatus.ACCEPTED : RequestStatus.REJECTED, "motif", "conseiller",
                    Instant.parse("2026-12-31T10:00:00Z").plusSeconds(hours * 3600L));
            requests.save(request);
        }

        call(get("/credit-requests/stats"), "CONSEILLER", null, null)
                .andExpect(jsonPath("$.pending").value(1))
                .andExpect(jsonPath("$.accepted").value(1))
                .andExpect(jsonPath("$.rejected").value(1))
                .andExpect(jsonPath("$.averageDecisionSeconds").value(3 * 3600));
        call(get("/credit-requests/stats?from=2026-12-01&to=2026-12-10"), "CONSEILLER", null, null)
                .andExpect(jsonPath("$.pending").value(1))
                .andExpect(jsonPath("$.accepted").value(0))
                .andExpect(jsonPath("$.averageDecisionSeconds").isEmpty());
    }

    @Test
    void telegramRequestIsSavedOnlyAfterConfirmation() {
        tools.linkTelegramAccount(linkService.createCode(1L).code(), telegram("chat-1"));

        assertThat(tools.submitCreditRequest(AMOUNT, 24, false, telegram("chat-1"))).contains("Récapitulatif");
        assertThat(requests.count()).isZero();

        String answer = tools.submitCreditRequest(AMOUNT, 24, true, telegram("chat-1"));
        CreditRequest saved = requests.findAll().getFirst();
        assertThat(answer).contains(saved.getReference());
        assertThat(saved.getCustomerId()).isEqualTo(1L);
        assertThat(saved.getChannel()).isEqualTo(Channel.TELEGRAM);
        assertThat(tools.getMyCreditRequests(telegram("chat-1"))).hasSize(1);
    }

    @Test
    void telegramAppliesTheSameValidation() {
        tools.linkTelegramAccount(linkService.createCode(1L).code(), telegram("chat-1"));

        assertThatThrownBy(() -> tools.submitCreditRequest(BigDecimal.ONE, 24, false, telegram("chat-1")))
                .hasMessageContaining("montant minimum");
        assertThatThrownBy(() -> tools.submitCreditRequest(AMOUNT, 1, true, telegram("chat-1")))
                .hasMessageContaining("durée minimum");
        assertThat(requests.count()).isZero();
    }

    @Test
    void telegramIdentityIsVerified() {
        String code = linkService.createCode(1L).code();
        tools.linkTelegramAccount(code, telegram("chat-1"));

        // Code deja utilise, conversation inconnue, appel sans identite Telegram
        assertThatThrownBy(() -> tools.linkTelegramAccount(code, telegram("chat-2"))).hasMessageContaining("invalide");
        assertThatThrownBy(() -> tools.getMyCreditRequests(telegram("chat-2"))).hasMessageContaining("non associé");
        assertThatThrownBy(() -> tools.submitCreditRequest(AMOUNT, 24, true, new McpMeta(Map.of())))
                .hasMessageContaining("uniquement depuis Telegram");
    }

    @Test
    void aConversationBelongsToOneCustomer() {
        tools.linkTelegramAccount(linkService.createCode(1L).code(), telegram("chat-1"));
        tools.linkTelegramAccount(linkService.createCode(2L).code(), telegram("chat-1"));

        assertThat(linkService.getCustomerId("chat-1")).isEqualTo(2L);
        assertThat(linkService.find(1L).linked()).isFalse();
    }
}
