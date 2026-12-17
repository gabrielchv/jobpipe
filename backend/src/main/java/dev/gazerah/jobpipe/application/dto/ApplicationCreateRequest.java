package dev.gazerah.jobpipe.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record ApplicationCreateRequest(
        @NotBlank @Size(max = 255) String company,
        @NotBlank @Size(max = 255) String role,
        // The value is rendered directly as an <a href>, so the scheme is a
        // security boundary: a `javascript:` or `data:` URL stored here would
        // execute when the owner clicked "Open job posting". Only http(s) is
        // accepted; blank stays allowed because the field is optional.
        @Size(max = 2048)
        @Pattern(regexp = "^(|https?://\\S+)$", message = "url must be an http or https URL")
        String url,
        @Size(max = 255) String location,
        @Size(max = 255) String salary,
        String notes,
        Instant appliedAt
) {
}
