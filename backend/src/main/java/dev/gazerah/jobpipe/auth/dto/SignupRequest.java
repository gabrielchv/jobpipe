package dev.gazerah.jobpipe.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank String fullName,
        @NotBlank String email,
        @NotBlank @Size(min = 8) String password
) {
}
