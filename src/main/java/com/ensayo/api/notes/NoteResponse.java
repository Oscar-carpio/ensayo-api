package com.ensayo.api.notes;

import java.util.UUID;

// canDelete lo calcula el servidor: true si la nota es tuya o si el setlist es tuyo.
// Así la app no tiene que saber quién es el dueño para enseñar la papelera.
public record NoteResponse(
        UUID id,
        String text,
        long createdAt,
        UUID authorId,
        String authorName,
        boolean canDelete
) {
}