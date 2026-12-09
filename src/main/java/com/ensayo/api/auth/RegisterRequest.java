package com.ensayo.api.auth;

import com.ensayo.api.user.Instrument;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;

// displayName e instruments son OPCIONALES: la app vieja (que solo manda email y contraseña)
// sigue pudiendo registrarse
public record RegisterRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @Size(max = 60) String displayName,
        Set<Instrument> instruments
) {

    public RegisterRequest(String email, String password) {
        this(email, password, null, null);
    }
}