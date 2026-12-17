package dev.gazerah.jobpipe.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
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
        // TEXT is unbounded; without a cap one request can store an arbitrarily
        // large body that is then returned on every list.
        @Size(max = 4000) String notes,
        // "Applied" cannot be in the future; a future timestamp would also keep
        // the application out of every stale/follow-up query until that date.
        @PastOrPresent
        Instant appliedAt
) {
}
