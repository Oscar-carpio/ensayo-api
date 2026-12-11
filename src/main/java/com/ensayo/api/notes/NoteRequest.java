package com.ensayo.api.notes;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NoteRequest(
        @NotBlank @Size(max = NoteRequest.MAX_LENGTH) String text
) {
    public static final int MAX_LENGTH = 1000;
}