package dev.lunov.bot.event;

import java.io.Serializable;

public record NewPhotoSessionEvent(
        String clientName,
        String clientEmail,
        String clientPhone,
        String sessionDate,
        String timeSlot) implements Serializable {
}
