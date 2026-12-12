package com.ensayo.api.live;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Una "sala" por setlist: quién está conectado y en qué canción va el líder.
// Vive solo en memoria. Si el servidor se reinicia, las apps se reconectan y el líder
// vuelve a mandar START: no hace falta guardarlo en la base de datos
final class LiveRoom {

    final UUID setlistId;
    // Por id de conexión. LinkedHashMap: conserva el orden en que entraron
    final Map<String, LiveConnection> connections = new LinkedHashMap<>();

    boolean live;
    LiveParticipant leader;
    String songId;
    long startedAt;
    // Cuándo se desconectó el líder. null = está conectado
    Long leaderLeftAt;

    LiveRoom(UUID setlistId) {
        this.setlistId = setlistId;
    }

    boolean isLeader(LiveParticipant participant) {
        return live && leader != null && leader.userId().equals(participant.userId());
    }

    boolean hasConnection(UUID userId) {
        return connections.values().stream()
                .anyMatch(c -> c.participant().userId().equals(userId));
    }

    void stop() {
        live = false;
        leader = null;
        songId = null;
        startedAt = 0;
        leaderLeftAt = null;
    }

    List<LiveMusician> musicians() {
        Map<UUID, LiveMusician> unique = new LinkedHashMap<>();
        for (LiveConnection connection : connections.values()) {
            LiveParticipant p = connection.participant();
            unique.putIfAbsent(p.userId(), LiveMusician.from(p));
        }
        return new ArrayList<>(unique.values());
    }

    // El mismo estado para todos, salvo youLead y canLead, que dependen de quién lo recibe
    LiveState stateFor(LiveParticipant to) {
        return new LiveState(
                LiveState.TYPE,
                setlistId,
                live,
                live ? leader.userId() : null,
                live ? leader.name() : null,
                live && leaderLeftAt == null,
                songId,
                startedAt,
                musicians(),
                isLeader(to),
                to.canLead()
        );
    }

    List<Delivery> broadcast() {
        return connections.values().stream()
                .map(c -> new Delivery(c, stateFor(c.participant())))
                .toList();
    }
}
