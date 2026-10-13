package dev.gazerah.jobpipe.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record ApplicationCreateRequest(
        @NotBlank @Size(max = 255) String company,
        @NotBlank @Size(max = 255) String role,
        @Size(max = 2048) String url,
        @Size(max = 255) String location,
        @Size(max = 255) String salary,
        String notes,
        Instant appliedAt
) {
}
