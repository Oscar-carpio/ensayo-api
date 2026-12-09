package com.ensayo.api.user;

import java.util.Set;
import java.util.UUID;

// Tu propio perfil: aquí sí va tu email completo
public record ProfileResponse(UUID id, String email, String displayName, Set<Instrument> instruments) {

    public static ProfileResponse from(User user) {
        return new ProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                Set.copyOf(user.getInstruments())
        );
    }
}