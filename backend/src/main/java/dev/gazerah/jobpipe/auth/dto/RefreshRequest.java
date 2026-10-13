package dev.gazerah.jobpipe.auth.dto;

public record RefreshRequest(
        jakarta.validation.constraints.@NotBlank String refreshToken
) {
}
