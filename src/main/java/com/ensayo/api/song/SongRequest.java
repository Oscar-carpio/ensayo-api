package com.ensayo.api.song;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SongRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 200) String artist,
        @NotBlank @Size(max = 10) String musicalKey,
        @NotNull String content,
        @Min(1) @Max(999) Integer bpm
) {

    // Constructor "sin bpm": así los tests que ya tenías siguen compilando igual
    public SongRequest(String title, String artist, String musicalKey, String content) {
        this(title, artist, musicalKey, content, null);
    }
}