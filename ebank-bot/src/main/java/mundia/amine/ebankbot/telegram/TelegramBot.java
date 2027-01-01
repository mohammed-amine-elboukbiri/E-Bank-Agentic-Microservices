package mundia.amine.ebankbot.telegram;

import jakarta.annotation.PostConstruct;
import mundia.amine.ebankbot.agents.EbankAIAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Component
@ConditionalOnProperty(name = "telegram.enabled", havingValue = "true", matchIfMissing = true)
public class TelegramBot extends TelegramLongPollingBot {

    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);
    private static final int TELEGRAM_MAX_LENGTH = 4096;

    static final String NON_TEXT_MESSAGE =
            "Je traite uniquement les messages texte. Veuillez m'écrire votre demande "
                    + "(par exemple : code d'association, demande de crédit ou suivi de vos demandes).";
    static final String SERVICE_UNAVAILABLE_MESSAGE =
            "Le service bancaire est momentanément indisponible. Merci de réessayer dans quelques instants.";

    private final String telegramBotToken;
    private final String botUsername;
    private final EbankAIAgent aiAgent;

    public TelegramBot(EbankAIAgent aiAgent,
                       @Value("${telegram.token:}") String telegramBotToken,
                       @Value("${telegram.bot-username:EBankMundiapolisBot}") String botUsername) {
        super(telegramBotToken);
        this.aiAgent = aiAgent;
        this.telegramBotToken = telegramBotToken;
        this.botUsername = botUsername;
    }

    @PostConstruct
    public void registerTelegramBot() {
        if (telegramBotToken == null || telegramBotToken.isBlank()) {
            log.warn("TELEGRAM_TOKEN non défini : le bot Telegram n'est pas enregistré.");
            return;
        }
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);
            log.info("Bot Telegram '{}' enregistré avec succès.", botUsername);
        } catch (TelegramApiException e) {
            log.error("Impossible d'enregistrer le bot Telegram : {}", e.getMessage(), e);
        }
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update == null || !update.hasMessage()) {
            return;
        }
        Message message = update.getMessage();
        Long chatId = message.getChatId();
        if (chatId == null) {
            return;
        }

        if (!message.hasText() || message.getText() == null || message.getText().isBlank()) {
            safeSendTextMessage(chatId, NON_TEXT_MESSAGE);
            return;
        }

        String query = message.getText().trim();
        try {
            sendTypingAction(chatId);
            String answer = aiAgent.chatForTelegram(new Prompt(query), chatId);
            if (answer == null || answer.isBlank()) {
                safeSendTextMessage(chatId, SERVICE_UNAVAILABLE_MESSAGE);
                return;
            }
            sendLongMessage(chatId, answer);
        } catch (Exception e) {
            log.error("Erreur lors du traitement du message Telegram pour le chat {} : {}", chatId, e.getMessage(), e);
            safeSendTextMessage(chatId, SERVICE_UNAVAILABLE_MESSAGE);
        }
    }

    @Override
    public String getBotUsername() {
        return botUsername;
    }

    @Override
    public String getBotToken() {
        return telegramBotToken;
    }

    protected void sendLongMessage(long chatId, String text) throws TelegramApiException {
        if (text.length() <= TELEGRAM_MAX_LENGTH) {
            sendTextMessage(chatId, text);
            return;
        }
        for (int start = 0; start < text.length(); start += TELEGRAM_MAX_LENGTH) {
            int end = Math.min(start + TELEGRAM_MAX_LENGTH, text.length());
            sendTextMessage(chatId, text.substring(start, end));
        }
    }

    private void safeSendTextMessage(long chatId, String text) {
        try {
            sendTextMessage(chatId, text);
        } catch (TelegramApiException e) {
            log.error("Impossible d'envoyer la réponse Telegram au chat {} : {}", chatId, e.getMessage());
        }
    }

    protected void sendTextMessage(long chatId, String text) throws TelegramApiException {
        SendMessage sendMessage = new SendMessage(String.valueOf(chatId), text);
        execute(sendMessage);
    }

    protected void sendTypingAction(long chatId) throws TelegramApiException {
        SendChatAction sendChatAction = new SendChatAction();
        sendChatAction.setChatId(String.valueOf(chatId));
        sendChatAction.setAction(ActionType.TYPING);
        execute(sendChatAction);
    }
}
