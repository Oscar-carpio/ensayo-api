package com.ensayo.api.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

// avatar, bio y city son OPCIONALES y funcionan así:
//   null (o no viene en el JSON) -> no se toca lo que hubiera
//   ""                            -> se borra
//   "algo"                        -> se guarda
// Así la app vieja de tus amigos, que solo manda nombre e instrumentos,
// no les borra el avatar cada vez que guardan el perfil.
public record ProfileRequest(
        @NotBlank @Size(min = 2, max = 60) String displayName,
        @NotNull Set<Instrument> instruments,
        @Size(max = 20) String avatar,
        @Size(max = 160) String bio,
        @Size(max = 60) String city
) {

    // Constructor de antes (solo nombre e instrumentos): los tests viejos siguen compilando
    public ProfileRequest(String displayName, Set<Instrument> instruments) {
        this(displayName, instruments, null, null, null);
    }
}