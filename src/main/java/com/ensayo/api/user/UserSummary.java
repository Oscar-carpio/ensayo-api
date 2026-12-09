package com.ensayo.api.user;

import java.util.Set;
import java.util.UUID;

// Lo que ves de OTRO usuario: nunca su email entero, solo una pista ("ca***@gmail.com")
// para distinguir a dos "Juan"
public record UserSummary(UUID id, String displayName, String maskedEmail, Set<Instrument> instruments) {

    public static UserSummary from(User user) {
        return new UserSummary(
                user.getId(),
                user.getDisplayName(),
                mask(user.getEmail()),
                Set.copyOf(user.getInstruments())
        );
    }

    static String mask(String email) {
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        // Como mucho 2 letras, y nunca la parte de antes de la @ entera ("ab@x.com" -> "a***@x.com")
        int visible = Math.min(2, at - 1);
        return email.substring(0, visible) + "***" + email.substring(at);
    }
}