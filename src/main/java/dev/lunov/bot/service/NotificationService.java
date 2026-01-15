package dev.lunov.bot.service;


import dev.lunov.bot.client.Bot;
import dev.lunov.bot.event.NewPhotoSessionEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final Bot bot;

    @RabbitListener(queues = "sessions")
    public void onMessage(NewPhotoSessionEvent event) {
        log.info("Received event (listener): {}", event);
        bot.sendNotification(event);
    }
}
