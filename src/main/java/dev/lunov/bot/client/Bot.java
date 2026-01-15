package dev.lunov.bot.client;

import dev.lunov.bot.event.NewPhotoSessionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class Bot extends TelegramLongPollingBot {

    @Value("${telegram.bot.token}")
    private String botToken;

    @Value("${telegram.bot.username}")
    private String botUsername;


    private final OllamaChatClient aiChatClient;

    private long chatId;
    private boolean isWatching = false;

    private static final int MAX_REQUESTS_PER_MIN = 3;
    private static final String TEMPLATE_WATCH = """
            Updating! New session is booked.
            ___________________________________
            Client name: %s
            Client email: %s
            Client phone: %s
            Session date: %s
            Time slot: %s
            ___________________________________
            """;

    private final ConcurrentHashMap<Long, UserWindow> userWindows = new ConcurrentHashMap<>();

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage()  || !update.getMessage().hasText()) {
            return;
        }

        String userMessage = update.getMessage().getText();
        long chatId = update.getMessage().getChatId();

        if (userMessage.startsWith("/watch")) {
            setWatching(true);
            setChatId(chatId);
            sendTypingAction(chatId);
            sendText(chatId, "Great! I will sent you all updates about new sessions!.");
        }

        if (userMessage.startsWith("/stop")) {
            if (!isWatching) {
                sendText(chatId, "You are not subscribed to notifications.");
                return;
            }

            setWatching(false);
            sendTypingAction(chatId);
            sendText(chatId, "You will not receive any notifications about new sessions.");
            return;
        }

        if (!userMessage.startsWith("/ask") ) {
            sendText(chatId, "Type /ask <your question> to get an answer from the AI.");
            return;
        }


        if (isRateLimited(chatId)) {
            sendText(chatId, "Rate limit exceeded. Please wait a minute before asking again.");
        }

        String prompt = userMessage.substring(4).trim();
        if (prompt.isEmpty()) {
            sendText(chatId, "Please provide a question after /ask command.");
            return;
        }

        sendTypingAction(chatId);
        try {
            String answer = aiChatClient.ask(prompt);
            sendText(chatId, answer);
        } catch (IOException e) {
            log.error("Error asking for an answer from the AI.-- {}", e.getMessage());
            sendText(chatId, "Sorry, I couldn't get an answer at the moment. Please try again later.");
        }

    }

    @Override
    public String getBotUsername() {
        return botUsername;
    }

    @Override
    public String getBotToken() {
        return botToken;
    }

    private void sendTypingAction(long chatId) {
        SendChatAction action = new SendChatAction();
        action.setChatId(chatId);

        action.setAction(ActionType.TYPING);

        try {
            execute(action);
        } catch (TelegramApiException e) {
            log.error("Error sending typing action-- " + e.getMessage());
        }

    }

    private void sendText(long chatId, String text) {
        SendMessage msg = new SendMessage(String.valueOf(chatId), text);
        InlineKeyboardButton button = new InlineKeyboardButton();

        try {
            execute(msg);
        } catch (TelegramApiException e) {
            log.error("Error sending message-- " + e.getMessage());
        }
    }

    public void sendNotification(NewPhotoSessionEvent dto) {
        if (isWatching) {
            String message = String.format(TEMPLATE_WATCH,
                    dto.clientName(),
                    dto.clientEmail(),
                    dto.clientPhone(),
                    dto.sessionDate(),
                    dto.timeSlot());

            sendText(this.chatId, message);
        }
    }

    private boolean isRateLimited(long chatId) {
        Instant now = Instant.now();

        userWindows.compute(chatId, (id, window) -> {
            if (window == null || Duration.between(window.windowStart(), now).toMinutes() >= 1) {
                return new UserWindow(now, 1);
            }

            return new UserWindow(window.windowStart(), window.counter() + 1);

        });

        return userWindows.get(chatId).counter() > MAX_REQUESTS_PER_MIN;
    }


    void setWatching(boolean watching) {
        this.isWatching = watching;
    }

    void setChatId(long chatId) {
        this.chatId = chatId;
    }
}

record UserWindow(Instant windowStart, int counter) {
}

