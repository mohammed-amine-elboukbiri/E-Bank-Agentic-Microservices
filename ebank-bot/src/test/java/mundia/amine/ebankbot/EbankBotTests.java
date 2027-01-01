package mundia.amine.ebankbot;

import mundia.amine.ebankbot.agents.CreditConfirmationGuard;
import mundia.amine.ebankbot.agents.EbankAIAgent;
import mundia.amine.ebankbot.agents.GuardedSubmitCreditToolCallback;
import mundia.amine.ebankbot.telegram.TelegramBot;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.InMemoryChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import org.telegram.telegrambots.meta.api.objects.Chat;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.PhotoSize;
import org.telegram.telegrambots.meta.api.objects.Update;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EbankBotTests {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void confirmationGuardEnforcesSummaryShownInPreviousTurnAndPreventsReplay() {
        CreditConfirmationGuard guard = new CreditConfirmationGuard();
        AtomicInteger remoteCalls = new AtomicInteger();
        ToolCallback delegate = fakeSubmitCreditTool(remoteCalls);
        GuardedSubmitCreditToolCallback guarded = new GuardedSubmitCreditToolCallback(delegate, guard, objectMapper);
        ToolContext ctx = new ToolContext(Map.of(GuardedSubmitCreditToolCallback.CHAT_ID_KEY, "1001"));

        // 1. Direct confirmed=true without prior summary is blocked
        guard.beginTurn("1001");
        String blockedNoSummary = guarded.call("{\"amount\":50000,\"durationMonths\":24,\"confirmed\":true}", ctx);
        assertThat(blockedNoSummary).contains("Refusé");
        assertThat(remoteCalls.get()).isZero();

        // 2. Summary shown in turn 2
        guard.beginTurn("1001");
        String summary = guarded.call("{\"amount\":50000,\"durationMonths\":24,\"confirmed\":false}", ctx);
        assertThat(summary).contains("Récapitulatif");
        assertThat(remoteCalls.get()).isEqualTo(1);

        // 3. Same-turn confirmation immediately after summary is blocked
        String blockedSameTurn = guarded.call("{\"amount\":50000,\"durationMonths\":24,\"confirmed\":true}", ctx);
        assertThat(blockedSameTurn).contains("même message");
        assertThat(remoteCalls.get()).isEqualTo(1);

        // 4. Next turn with mismatched amount is blocked
        guard.beginTurn("1001");
        String blockedMismatch = guarded.call("{\"amount\":75000,\"durationMonths\":24,\"confirmed\":true}", ctx);
        assertThat(blockedMismatch).contains("ne correspond pas");
        assertThat(remoteCalls.get()).isEqualTo(1);

        // 5. Next turn with exact matching values succeeds once
        String saved = guarded.call("{\"amount\":50000.00,\"durationMonths\":24,\"confirmed\":true}", ctx);
        assertThat(saved).contains("Demande enregistrée");
        assertThat(remoteCalls.get()).isEqualTo(2);

        // 6. Replay/double-submit in subsequent turn is blocked
        guard.beginTurn("1001");
        String blockedReplay = guarded.call("{\"amount\":50000,\"durationMonths\":24,\"confirmed\":true}", ctx);
        assertThat(blockedReplay).contains("aucun récapitulatif");
        assertThat(remoteCalls.get()).isEqualTo(2);
    }

    @Test
    void interruptedRequestNeverCreatesCredit() {
        CreditConfirmationGuard guard = new CreditConfirmationGuard();
        AtomicInteger remoteCalls = new AtomicInteger();
        ToolCallback delegate = fakeSubmitCreditTool(remoteCalls);
        GuardedSubmitCreditToolCallback guarded = new GuardedSubmitCreditToolCallback(delegate, guard, objectMapper);
        ToolContext ctx = new ToolContext(Map.of(GuardedSubmitCreditToolCallback.CHAT_ID_KEY, "3003"));

        guard.beginTurn("3003");
        String summary = guarded.call("{\"amount\":20000,\"durationMonths\":12,\"confirmed\":false}", ctx);
        assertThat(summary).contains("Récapitulatif");
        assertThat(remoteCalls.get()).isEqualTo(1);

        // User sends a new unrelated question or cancels instead of confirming
        guard.beginTurn("3003");
        // No confirmed=true call is sent; different user cannot confirm user 3003's pending summary
        guard.beginTurn("4004");
        String otherUserBlocked = guarded.call("{\"amount\":20000,\"durationMonths\":12,\"confirmed\":true}",
                new ToolContext(Map.of(GuardedSubmitCreditToolCallback.CHAT_ID_KEY, "4004")));
        assertThat(otherUserBlocked).contains("Refusé");
        assertThat(remoteCalls.get()).isEqualTo(1);
    }

    @Test
    void twoTelegramUsersHaveIsolatedChatMemoryAndTelegramChatIdContext() {
        ChatMemory memory = MessageWindowChatMemory.builder()
                .chatMemoryRepository(new InMemoryChatMemoryRepository())
                .build();
        ChatModel chatModel = mock(ChatModel.class);
        List<Map<String, Object>> capturedContexts = new ArrayList<>();
        when(chatModel.getOptions()).thenReturn(ToolCallingChatOptions.builder().build());
        when(chatModel.call(any(Prompt.class))).thenAnswer(inv -> {
            Prompt p = inv.getArgument(0);
            if (p.getOptions() instanceof ToolCallingChatOptions opts) {
                capturedContexts.add(opts.getToolContext());
            }
            String userText = p.getContents();
            return new ChatResponse(List.of(new Generation(new AssistantMessage("Echo: " + userText))));
        });

        ToolCallbackProvider emptyTools = () -> new ToolCallback[0];
        EbankAIAgent agent = new EbankAIAgent(
                ChatClient.builder(chatModel),
                memory,
                emptyTools,
                new CreditConfirmationGuard(),
                objectMapper
        );

        agent.chatForTelegram(new Prompt("Je suis Client 1"), 1001L);
        agent.chatForTelegram(new Prompt("Je suis Client 2"), 2002L);

        assertThat(capturedContexts).hasSize(2);
        assertThat(capturedContexts.get(0)).containsEntry(GuardedSubmitCreditToolCallback.CHAT_ID_KEY, "1001");
        assertThat(capturedContexts.get(1)).containsEntry(GuardedSubmitCreditToolCallback.CHAT_ID_KEY, "2002");

        assertThat(memory.get("telegram-1001"))
                .anyMatch(m -> m.getText().contains("Client 1"))
                .noneMatch(m -> m.getText().contains("Client 2"));
        assertThat(memory.get("telegram-2002"))
                .anyMatch(m -> m.getText().contains("Client 2"))
                .noneMatch(m -> m.getText().contains("Client 1"));
    }

    @Test
    void telegramBotHandlesNonTextMessagesAndServiceErrorsGracefully() {
        EbankAIAgent aiAgent = mock(EbankAIAgent.class);
        List<String> sentMessages = new ArrayList<>();
        TelegramBot bot = new TelegramBot(aiAgent, "dummy-token", "TestBot") {
            @Override
            protected void sendTextMessage(long chatId, String text) {
                sentMessages.add(chatId + ":" + text);
            }

            @Override
            protected void sendTypingAction(long chatId) {
                // No HTTP call in unit tests
            }
        };

        // 1. Photo/non-text message without text
        Update photoUpdate = new Update();
        Message photoMessage = new Message();
        Chat chat = new Chat();
        chat.setId(555L);
        photoMessage.setChat(chat);
        photoMessage.setPhoto(List.of(new PhotoSize()));
        photoUpdate.setMessage(photoMessage);

        bot.onUpdateReceived(photoUpdate);
        verifyNoInteractions(aiAgent);
        assertThat(sentMessages).hasSize(1);
        assertThat(sentMessages.getFirst()).startsWith("555:Je traite uniquement les messages texte");

        // 2. Service down exception when calling AI agent
        when(aiAgent.chatForTelegram(any(Prompt.class), eq(555L)))
                .thenThrow(new IllegalStateException("credit-service unavailable"));

        Update textUpdate = new Update();
        Message textMessage = new Message();
        textMessage.setChat(chat);
        textMessage.setText("Où en est ma demande ?");
        textUpdate.setMessage(textMessage);

        bot.onUpdateReceived(textUpdate);
        assertThat(sentMessages).hasSize(2);
        assertThat(sentMessages.get(1)).startsWith("555:Le service bancaire est momentanément indisponible");
    }

    private ToolCallback fakeSubmitCreditTool(AtomicInteger callCounter) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder()
                        .name("credit_service_submitCreditRequest")
                        .description("Submit credit request")
                        .inputSchema("{}")
                        .build();
            }

            @Override
            public ToolMetadata getToolMetadata() {
                return ToolMetadata.builder().build();
            }

            @Override
            public String call(String toolInput) {
                return call(toolInput, null);
            }

            @Override
            public String call(String toolInput, ToolContext toolContext) {
                callCounter.incrementAndGet();
                if (toolInput.contains("\"confirmed\":true")) {
                    return "Demande enregistrée avec la référence CR-TEST1234";
                }
                return "Récapitulatif : crédit de " + BigDecimal.valueOf(50000).toPlainString() + " sur 24 mois.";
            }
        };
    }
}
