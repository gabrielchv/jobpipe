package dev.gazerah.jobpipe.application.dto;

import dev.gazerah.jobpipe.application.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
        @NotNull ApplicationStatus status
) {
}
