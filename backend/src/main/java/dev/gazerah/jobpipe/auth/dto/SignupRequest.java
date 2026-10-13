package dev.gazerah.jobpipe.auth.dto;

public record SignupRequest(
        jakarta.validation.constraints.@NotBlank String fullName,
        jakarta.validation.constraints.@NotBlank String email,
        jakarta.validation.constraints.@NotBlank @jakarta.validation.constraints.Size(min = 8) String password
) {
}
