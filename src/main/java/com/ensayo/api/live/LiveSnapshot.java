package com.ensayo.api.live;

import java.util.UUID;

// Un directo activo, visto desde fuera (sin las conexiones)
public record LiveSnapshot(
        UUID setlistId,
        LiveMusician leader,
        boolean leaderOnline,
        String songId,
        long startedAt,
        int musicians
) {
}
