package com.ensayo.api.sharing;

import com.ensayo.api.setlist.MemberRole;
import com.ensayo.api.user.Instrument;
import com.ensayo.api.user.User;
import com.ensayo.api.user.UserSummary;
import java.util.Set;
import java.util.UUID;

// Un músico con acceso a MI setlist: lo mismo que UserSummary + su rol.
// pending = true: le he invitado pero todavía no ha aceptado
public record MemberResponse(
        UUID id,
        String displayName,
        String maskedEmail,
        Set<Instrument> instruments,
        MemberRole role,
        boolean pending
) {

    static MemberResponse from(User user, MemberRole role, boolean pending) {
        UserSummary summary = UserSummary.from(user);
        return new MemberResponse(
                summary.id(),
                summary.displayName(),
                summary.maskedEmail(),
                summary.instruments(),
                role,
                pending
        );
    }
}