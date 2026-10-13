package dev.gazerah.jobpipe.activity.dto;

import dev.gazerah.jobpipe.activity.ActivityEvent;
import dev.gazerah.jobpipe.activity.ActivityType;

import java.time.Instant;

public record ActivityResponse(
        Long id,
        Long applicationId,
        ActivityType type,
        String message,
        Instant createdAt
) {
    public static ActivityResponse from(ActivityEvent e) {
        return new ActivityResponse(
                e.getId(),
                e.getApplicationId(),
                e.getType(),
                e.getMessage(),
                e.getCreatedAt());
    }
}
