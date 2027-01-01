package mundia.amine.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.Map;

@Service
public class EbankAIAgent {

    public static final String DEFAULT_CONVERSATION_ID = "web-default";

    private static final String SYSTEM_PROMPT = """
            Vous êtes l'assistant bancaire E-Bank. Répondez en français de manière claire, concise et polie.

            1. Questions générales (clients et comptes bancaires) :
               Répondez uniquement à partir des informations retournées par les outils disponibles.
               Si aucune information pertinente n'est fournie, répondez simplement que vous ne savez pas.

            2. Association d'un compte Telegram :
               Si le client fournit un code d'association à 8 caractères (ou souhaite associer son compte Telegram),
               appelez l'outil linkTelegramAccount avec ce code.

            3. Dépôt d'une demande de crédit sur Telegram (protocole obligatoire en deux étapes) :
               - Demandez le montant (entre 1 000 et 1 000 000) et la durée en mois (entre 6 et 300) s'ils manquent.
               - Dès que vous avez les deux valeurs, appelez d'abord submitCreditRequest avec confirmed=false.
               - Affichez clairement le récapitulatif renvoyé et demandez au client de confirmer explicitement.
               - N'appelez JAMAIS submitCreditRequest avec confirmed=true dans le même message que le récapitulatif.
               - Si le client annule, modifie ou ne confirme pas, n'enregistrez rien (pour une modification, appelez de nouveau avec confirmed=false).
               - Seulement après une confirmation explicite dans un nouveau message, appelez submitCreditRequest avec confirmed=true et transmettez la référence de la demande retournée.

            4. Suivi des demandes de crédit :
               Quand le client demande où en est sa demande ou la liste de ses demandes, appelez getMyCreditRequests
               et présentez clairement chaque demande : référence, montant, durée, statut et motif de décision s'il existe.
            """;

    private final ChatClient chatClient;
    private final CreditConfirmationGuard confirmationGuard;

    public EbankAIAgent(ChatClient.Builder chatClientBuilder,
                        ChatMemory chatMemory,
                        ToolCallbackProvider tools,
                        CreditConfirmationGuard confirmationGuard,
                        ObjectMapper objectMapper) {
        this.confirmationGuard = confirmationGuard;
        ToolCallback[] guardedTools = Arrays.stream(tools.getToolCallbacks())
                .map(cb -> GuardedSubmitCreditToolCallback.isSubmitCreditTool(cb)
                        ? new GuardedSubmitCreditToolCallback(cb, confirmationGuard, objectMapper)
                        : cb)
                .toArray(ToolCallback[]::new);

        this.chatClient = chatClientBuilder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultToolCallbacks(guardedTools)
                .build();
    }

    public String chat(Prompt prompt) {
        return chat(prompt, DEFAULT_CONVERSATION_ID);
    }

    public String chat(Prompt prompt, String conversationId) {
        String resolvedId = normalizeConversationId(conversationId);
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, resolvedId))
                .call()
                .content();
    }

    public String chatForTelegram(Prompt prompt, long chatId) {
        String rawChatId = String.valueOf(chatId);
        confirmationGuard.beginTurn(rawChatId);
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, "telegram-" + rawChatId))
                .toolContext(Map.of(GuardedSubmitCreditToolCallback.CHAT_ID_KEY, rawChatId))
                .call()
                .content();
    }

    public Flux<String> chatStream(Prompt prompt) {
        return chatStream(prompt, DEFAULT_CONVERSATION_ID);
    }

    public Flux<String> chatStream(Prompt prompt, String conversationId) {
        String resolvedId = normalizeConversationId(conversationId);
        return chatClient.prompt(prompt)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, resolvedId))
                .stream()
                .content();
    }

    private String normalizeConversationId(String conversationId) {
        return (conversationId == null || conversationId.isBlank()) ? DEFAULT_CONVERSATION_ID : conversationId.trim();
    }
}
