package mundia.amine.ebankbot.agents;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.metadata.ToolMetadata;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Intercepte les appels MCP vers submitCreditRequest afin d'imposer dans le code
 * le passage par un recapitulatif (confirmed=false) avant tout enregistrement (confirmed=true).
 */
public class GuardedSubmitCreditToolCallback implements ToolCallback {

    public static final String CHAT_ID_KEY = "telegramChatId";
    public static final String TOOL_NAME = "submitCreditRequest";

    private final ToolCallback delegate;
    private final CreditConfirmationGuard guard;
    private final ObjectMapper objectMapper;

    public GuardedSubmitCreditToolCallback(ToolCallback delegate,
                                           CreditConfirmationGuard guard,
                                           ObjectMapper objectMapper) {
        this.delegate = delegate;
        this.guard = guard;
        this.objectMapper = objectMapper;
    }

    public static boolean isSubmitCreditTool(ToolCallback callback) {
        String name = callback.getToolDefinition().name();
        return TOOL_NAME.equals(name) || name.endsWith("_" + TOOL_NAME) || name.endsWith("." + TOOL_NAME);
    }

    @Override
    public ToolDefinition getToolDefinition() {
        return delegate.getToolDefinition();
    }

    @Override
    public ToolMetadata getToolMetadata() {
        return delegate.getToolMetadata();
    }

    @Override
    public String call(String toolInput) {
        return call(toolInput, null);
    }

    @Override
    public String call(String toolInput, ToolContext toolContext) {
        JsonNode root = parseArgs(toolInput);
        BigDecimal amount = readBigDecimal(root.get("amount"));
        Integer durationMonths = readInteger(root.get("durationMonths"));
        boolean confirmed = root.has("confirmed") && !root.get("confirmed").isNull() && root.get("confirmed").asBoolean();
        String chatId = extractChatId(toolContext);

        if (confirmed) {
            Optional<String> rejection = guard.validateConfirmation(chatId, amount, durationMonths);
            if (rejection.isPresent()) {
                return rejection.get();
            }
            String result = delegate.call(toolInput, toolContext);
            if (result != null && result.contains("Demande enregistrée")) {
                guard.consumeSummary(chatId);
            }
            return result;
        }

        String result = delegate.call(toolInput, toolContext);
        if (chatId != null && amount != null && durationMonths != null
                && result != null && result.contains("Récapitulatif")) {
            guard.recordSummaryShown(chatId, amount, durationMonths);
        }
        return result;
    }

    private JsonNode parseArgs(String toolInput) {
        try {
            return objectMapper.readTree(toolInput == null || toolInput.isBlank() ? "{}" : toolInput);
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }

    private BigDecimal readBigDecimal(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.decimalValue();
        }
        try {
            return new BigDecimal(node.asString().trim());
        } catch (Exception e) {
            return null;
        }
    }

    private Integer readInteger(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isIntegralNumber()) {
            return node.intValue();
        }
        try {
            return Integer.valueOf(node.asString().trim());
        } catch (Exception e) {
            return null;
        }
    }

    private String extractChatId(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            return null;
        }
        Object raw = toolContext.getContext().get(CHAT_ID_KEY);
        if (raw == null) {
            return null;
        }
        String value = raw.toString().trim();
        return value.isEmpty() ? null : value;
    }
}
