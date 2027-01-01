package mundia.amine.creditservice.mcp;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import mundia.amine.creditservice.dto.*;
import mundia.amine.creditservice.entities.Channel;
import mundia.amine.creditservice.exception.TelegramLinkException;
import mundia.amine.creditservice.service.*;
import org.springframework.ai.mcp.annotation.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Outils appeles par le chatbot Telegram. L'identifiant de la conversation est lu dans les metadonnees
 * ajoutees par le code du bot : le modele de langage ne peut ni le voir ni le choisir.
 */
@Component
public class CreditMcpTools {

    public static final String CHAT_ID = "telegramChatId";

    private final CreditRequestService creditRequestService;
    private final TelegramLinkService telegramLinkService;

    public CreditMcpTools(CreditRequestService creditRequestService, TelegramLinkService telegramLinkService) {
        this.creditRequestService = creditRequestService;
        this.telegramLinkService = telegramLinkService;
    }

    @McpTool(name = "linkTelegramAccount",
            description = "Associe la conversation Telegram au client E-Bank grâce au code affiché dans son espace client")
    public String linkTelegramAccount(@McpToolParam(description = "Code de 8 caractères fourni par le client") String code,
                                      McpMeta meta) {
        telegramLinkService.link(chatId(meta), code);
        return "Compte Telegram associé";
    }

    @McpTool(name = "submitCreditRequest", description = """
            Dépose une demande de crédit pour le client de la conversation.
            Appeler d'abord avec confirmed=false pour obtenir le récapitulatif et le montrer au client.
            Appeler avec confirmed=true uniquement après une réponse explicite du client qui confirme ce récapitulatif.""")
    public String submitCreditRequest(
            @McpToolParam(description = "Montant du crédit") BigDecimal amount,
            @McpToolParam(description = "Durée du crédit en mois") Integer durationMonths,
            @McpToolParam(description = "true seulement si le client a confirmé le récapitulatif") Boolean confirmed,
            McpMeta meta) {
        Long customerId = telegramLinkService.getCustomerId(chatId(meta));
        NewCreditRequest request = new NewCreditRequest(amount, durationMonths);
        try {
            if (!Boolean.TRUE.equals(confirmed)) {
                creditRequestService.check(request);
                return "Récapitulatif : crédit de %s sur %d mois. Rien n'est enregistré : demander au client de confirmer."
                        .formatted(amount.toPlainString(), durationMonths);
            }
            return "Demande enregistrée avec la référence "
                    + creditRequestService.submit(customerId, request, Channel.TELEGRAM).reference();
        } catch (ConstraintViolationException e) {
            throw new IllegalArgumentException(e.getConstraintViolations().stream()
                    .map(ConstraintViolation::getMessage).sorted().collect(Collectors.joining(". ")));
        }
    }

    @McpTool(name = "getMyCreditRequests",
            description = "Liste les demandes de crédit du client de la conversation, avec leur statut et le motif de la décision")
    public List<CreditRequestView> getMyCreditRequests(McpMeta meta) {
        return creditRequestService.findByCustomer(telegramLinkService.getCustomerId(chatId(meta)));
    }

    private String chatId(McpMeta meta) {
        Object chatId = meta == null ? null : meta.get(CHAT_ID);
        if (chatId == null) throw new TelegramLinkException("Cet outil est disponible uniquement depuis Telegram");
        return chatId.toString();
    }
}
