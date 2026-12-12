package com.ensayo.api.live;

import java.util.List;
import java.util.UUID;

// "Así está el directo ahora mismo". Se manda entero cada vez que algo cambia:
// la app no tiene que ir sumando cambios, solo pintar el último estado que le llega
public record LiveState(
        String type,
        UUID setlistId,
        // false = nadie está dirigiendo (todavía, o ya terminó)
        boolean live,
        UUID leaderId,
        String leaderName,
        // false = el líder perdió la conexión (túnel, sin cobertura...). Se espera 10 min
        boolean leaderOnline,
        // La canción en la que está el líder (el mismo id en todos los móviles gracias a la sync)
        String songId,
        long startedAt,
        // Quién está conectado ahora (sin repetir si alguien tiene dos móviles)
        List<LiveMusician> musicians,
        // Calculados PARA CADA destinatario: la app no necesita saber su propio id
        boolean youLead,
        boolean canLead
) implements LiveEvent {

    public static final String TYPE = "STATE";
}
