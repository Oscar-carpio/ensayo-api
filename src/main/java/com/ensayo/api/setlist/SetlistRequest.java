package com.ensayo.api.setlist;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record SetlistRequest(
        @NotBlank @Size(max = 200) String name,
        Long date,
        @NotNull @Size(max = 200) @Valid List<SetlistItemRequest> items
) {
}