package com.ensayo.api.live;

import java.util.UUID;

// Un directo activo que puedes ver: para el aviso "Unirse" de la pantalla de Inicio
public record LiveSessionResponse(
        UUID setlistId,
        String setlistName,
        // true = el setlist es tuyo; false = te lo compartieron. La app abre uno u otro
        boolean yours,
        LiveMusician leader,
        boolean leaderOnline,
        String songId,
        long startedAt,
        int musicians,
        // true = lo diriges tú (en otro móvil): la app no te enseña "Unirse"
        boolean youLead
) {
}
