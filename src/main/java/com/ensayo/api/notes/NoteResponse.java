package com.ensayo.api.notes;

import com.ensayo.api.user.Avatar;
import java.util.UUID;

// canDelete lo calcula el servidor: true si la nota es tuya o si el setlist es tuyo.
// Así la app no tiene que saber quién es el dueño para enseñar la papelera.
public record NoteResponse(
        UUID id,
        String text,
        long createdAt,
        UUID authorId,
        String authorName,
        // Guía 25: el avatar del autor (null = la app enseña sus iniciales)
        Avatar authorAvatar,
        boolean canDelete
) {
}