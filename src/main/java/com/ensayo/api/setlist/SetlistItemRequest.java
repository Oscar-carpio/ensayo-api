package com.ensayo.api.setlist;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record SetlistItemRequest(
        @NotNull UUID songId,
        @Min(-11) @Max(11) int semitones
) {
}