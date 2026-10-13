package dev.gazerah.jobpipe.reminder;

import java.time.Instant;

public record ReminderPayload(
        Long applicationId,
        String company,
        String role,
        String message,
        Instant sentAt
) {
}
