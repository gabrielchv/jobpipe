package dev.gazerah.jobpipe.auth.dto;

public record LoginRequest(
        jakarta.validation.constraints.@NotBlank String email,
        jakarta.validation.constraints.@NotBlank String password
) {
}
