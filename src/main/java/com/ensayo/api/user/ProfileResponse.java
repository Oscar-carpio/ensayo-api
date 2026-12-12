package com.ensayo.api.user;

import java.util.Set;
import java.util.UUID;

// Tu propio perfil: aquí sí va tu email completo.
// avatar, bio y city pueden ser null (no los has rellenado)
public record ProfileResponse(
        UUID id,
        String email,
        String displayName,
        Set<Instrument> instruments,
        Avatar avatar,
        String bio,
        String city
) {

    public static ProfileResponse from(User user) {
        return new ProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                Set.copyOf(user.getInstruments()),
                user.getAvatar(),
                user.getBio(),
                user.getCity()
        );
    }
}