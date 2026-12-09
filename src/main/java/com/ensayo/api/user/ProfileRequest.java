package com.ensayo.api.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record ProfileRequest(
        @NotBlank @Size(min = 2, max = 60) String displayName,
        @NotNull Set<Instrument> instruments
) {
}