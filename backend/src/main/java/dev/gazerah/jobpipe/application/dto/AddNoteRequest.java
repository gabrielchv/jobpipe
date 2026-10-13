package dev.gazerah.jobpipe.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddNoteRequest(
        @NotBlank @Size(max = 500) String message
) {
}
