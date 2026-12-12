package com.ensayo.api.live;

import com.ensayo.api.user.Avatar;
import java.util.UUID;

// Quién está al otro lado de una conexión. Se calcula UNA vez, al conectarse (handshake).
// canLead: el dueño del setlist o un músico EDITOR pueden dirigir el directo
public record LiveParticipant(UUID userId, String name, Avatar avatar, boolean canLead) {
}
