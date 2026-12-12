package com.ensayo.api.user;

import java.util.Arrays;
import java.util.Optional;

// La lista de avatares que se pueden elegir. El servidor SOLO guarda el nombre ("MICRO");
// el dibujo y el color están dentro de la app. Así no hay que subir imágenes al VPS.
// Se guarda como texto: añadir uno nuevo al final no rompe los datos viejos.
public enum Avatar {
    MICRO,
    AURICULARES,
    NOTA,
    PIANO,
    ALTAVOZ,
    DISCO,
    ONDAS,
    ESTRELLA,
    CORAZON,
    FUEGO,
    RAYO,
    LUNA;

    // "micro" o "MICRO" -> MICRO; un nombre que no existe -> vacío (en vez de excepción)
    public static Optional<Avatar> parse(String key) {
        return Arrays.stream(values())
                .filter(avatar -> avatar.name().equalsIgnoreCase(key.trim()))
                .findFirst();
    }
}