package org.mekkaoui.imane.ebankbot.telegram;

import jakarta.annotation.PostConstruct;
import org.mekkaoui.imane.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "telegram.enabled", havingValue = "true")
public class TelegramBot extends TelegramLongPollingBot {

    @Value("${telegram.token}")
    private String telegramBotToken;

    @Value("${telegram.username}")
    private String telegramBotUsername;

    private final java.util.Optional<EbankAIAgent> aiAgent;
    private final CreditConversation credits;

    public TelegramBot(java.util.Optional<EbankAIAgent> aiAgent, CreditConversation credits) {
        this.credits = credits;
        this.aiAgent = aiAgent;
    }

    @PostConstruct
    public void registerTelegramBot() {
        try {
            TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);
            api.registerBot(this);

            System.out.println("========================================");
            System.out.println("Telegram Bot registered successfully!");
            System.out.println("Bot: " + telegramBotUsername);
            System.out.println("========================================");

        } catch (TelegramApiException e) {
            throw new RuntimeException("Failed to register Telegram bot", e);
        }
    }

    @Override
    public void onUpdateReceived(Update telegramRequest) {

        if (!telegramRequest.hasMessage()) return;
        var message = telegramRequest.getMessage();
        Long chatId = message.getChatId();
        if (message.getFrom() == null || Boolean.TRUE.equals(message.getFrom().getIsBot())) return;
        String query = message.hasText() ? message.getText() : message.getCaption();
        if (query == null || query.isBlank()) {
            sendMessage(chatId, "Je peux traiter du texte ou une légende.");
            return;
        }
        boolean privateChat = message.isUserMessage() && chatId.equals(message.getFrom().getId());
        if (!privateChat && (query.strip().startsWith("/") || query.contains("/lier"))) {
            sendMessage(chatId, "Utilisez le chat privé du bot pour vos opérations de crédit.");
            return;
        }
        try {
            if (privateChat && !message.hasText() && query.strip().equalsIgnoreCase("CONFIRMER")) {
                sendMessage(chatId, "La confirmation doit être un message texte.");
                return;
            }
            String reply = privateChat ? credits.handle(message.getFrom().getId(), query) : null;
            if (reply == null) {
                sendTypingQuestion(chatId);
                reply = aiAgent.map(agent -> agent.chat(new Prompt(query), "telegram-" + chatId))
                        .orElse("Utilisez /lier CODE, /credit, /demandes ou /annuler.");
            }
            for (int i = 0; i < reply.length(); i += 4000) {
                sendMessage(chatId, reply.substring(i, Math.min(reply.length(), i + 4000)));
            }
        } catch (Exception e) {
            sendMessage(chatId, "Service indisponible. Vérifiez /demandes avant de recommencer.");
        }
    }

    /**
     * Displays the "typing..." status in Telegram
     */
    private void sendTypingQuestion(Long chatId) {
        try {
            SendChatAction action = new SendChatAction();
            action.setChatId(chatId.toString());
            action.setAction(ActionType.TYPING);
            execute(action);
        } catch (TelegramApiException e) {
            System.err.println("Envoi du statut Telegram impossible.");
        }
    }

    /**
     * Sends a text message to a Telegram chat
     */
    private void sendMessage(Long chatId, String text) {

        try {

            SendMessage message = new SendMessage();

            message.setChatId(chatId.toString());
            message.setText(text);

            execute(message);

        } catch (TelegramApiException e) {
            System.err.println("Envoi du message Telegram impossible.");
        }
    }

    /**
     * Telegram bot username
     */
    @Override
    public String getBotUsername() {
        return telegramBotUsername;
    }

    /**
     * Telegram bot token
     */
    @Override
    public String getBotToken() {
        return telegramBotToken;
    }
}
