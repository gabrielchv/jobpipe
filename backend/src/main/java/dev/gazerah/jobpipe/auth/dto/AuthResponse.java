package dev.gazerah.jobpipe.auth.dto;

public record AuthResponse(
        String token,
        String refreshToken,
        Long id,
        String fullName,
        String email
) {
}
