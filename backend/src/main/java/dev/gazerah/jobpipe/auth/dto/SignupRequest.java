package dev.gazerah.jobpipe.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The signup body.
 *
 * The bounds mirror the columns in `V1__init.sql`: `full_name` and `email` are
 * `VARCHAR(255)`. Without a `@Size(max = 255)` a 300-character name passed
 * validation and then failed at the database with a constraint violation, which
 * the generic handler turned into a 500 — a client error reported as a server
 * fault. `@Email` rejects a string that is obviously not an address, and the
 * password upper bound exists because BCrypt only reads the first 72 bytes:
 * accepting more would silently ignore the tail.
 */
public record SignupRequest(
        @NotBlank @Size(max = 255) String fullName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72) String password
) {
}
