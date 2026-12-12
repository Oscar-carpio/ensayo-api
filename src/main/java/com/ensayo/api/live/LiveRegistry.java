package com.ensayo.api.live;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

// El "cerebro" del directo. No sabe nada de WebSocket ni de JSON: recibe conexiones y
// órdenes, y devuelve qué hay que mandar a quién (List<Delivery>).
// Todos los métodos son synchronized: llegan mensajes de varios móviles a la vez
// (cada uno en su hilo) y así nunca se pisan. Con pocas salas es más que suficiente.
@Component
public class LiveRegistry {

    // Si el líder no vuelve en este tiempo, el directo se cierra solo
    static final Duration LEADER_GRACE = Duration.ofMinutes(10);

    private final Map<UUID, LiveRoom> rooms = new HashMap<>();
    private final Clock clock;

    @Autowired
    public LiveRegistry() {
        this(Clock.systemUTC());
    }

    // Para los tests: un reloj que podemos adelantar a mano
    LiveRegistry(Clock clock) {
        this.clock = clock;
    }

    public synchronized List<Delivery> join(UUID setlistId, LiveConnection connection) {
        LiveRoom room = rooms.computeIfAbsent(setlistId, LiveRoom::new);
        room.connections.put(connection.id(), connection);
        // El líder vuelve tras perder la conexión: ya no está "fuera"
        if (room.isLeader(connection.participant())) {
            room.leaderLeftAt = null;
        }
        return room.broadcast();
    }

    public synchronized List<Delivery> leave(UUID setlistId, LiveConnection connection) {
        LiveRoom room = rooms.get(setlistId);
        if (room == null || room.connections.remove(connection.id()) == null) {
            return List.of();
        }
        if (room.connections.isEmpty()) {
            // No queda nadie: fuera la sala (y el directo, si lo había)
            rooms.remove(setlistId);
            return List.of();
        }
        LiveParticipant who = connection.participant();
        if (room.isLeader(who) && !room.hasConnection(who.userId())) {
            room.leaderLeftAt = clock.millis();
        }
        return room.broadcast();
    }

    public synchronized List<Delivery> handle(UUID setlistId, LiveConnection connection, LiveCommand command) {
        LiveRoom room = rooms.get(setlistId);
        if (room == null || !room.connections.containsKey(connection.id())) {
            return error(connection, "No estás conectado a este directo");
        }
        String type = command == null || command.type() == null ? "" : command.type();
        return switch (type) {
            case LiveCommand.START -> start(room, connection, command.songId());
            case LiveCommand.GOTO -> goTo(room, connection, command.songId());
            case LiveCommand.END -> end(room, connection);
            default -> error(connection, "Mensaje desconocido: " + type);
        };
    }

    // START también sirve para "he vuelto": la app lo repite al reconectarse
    private List<Delivery> start(LiveRoom room, LiveConnection connection, String songId) {
        LiveParticipant who = connection.participant();
        if (!who.canLead()) {
            return error(connection, "Solo el dueño o un músico con permiso de edición pueden dirigir");
        }
        if (room.live && !room.isLeader(who)) {
            return error(connection, room.leader.name() + " ya está dirigiendo este directo");
        }
        if (isBlank(songId)) {
            return error(connection, "Falta la canción");
        }
        if (!room.live) {
            room.live = true;
            room.leader = who;
            room.startedAt = clock.millis();
        }
        room.songId = songId;
        room.leaderLeftAt = null;
        return room.broadcast();
    }

    private List<Delivery> goTo(LiveRoom room, LiveConnection connection, String songId) {
        if (!room.isLeader(connection.participant())) {
            return error(connection, "Solo el líder puede cambiar de canción");
        }
        if (isBlank(songId)) {
            return error(connection, "Falta la canción");
        }
        if (songId.equals(room.songId)) {
            return List.of();
        }
        room.songId = songId;
        return room.broadcast();
    }

    private List<Delivery> end(LiveRoom room, LiveConnection connection) {
        if (!room.isLeader(connection.participant())) {
            return error(connection, "Solo el líder puede terminar el directo");
        }
        room.stop();
        return room.broadcast();
    }

    // Lo llama una tarea programada cada minuto
    public synchronized List<Delivery> expireAbandoned() {
        long now = clock.millis();
        List<Delivery> deliveries = new ArrayList<>();
        for (LiveRoom room : rooms.values()) {
            if (room.live && room.leaderLeftAt != null
                    && now - room.leaderLeftAt >= LEADER_GRACE.toMillis()) {
                room.stop();
                deliveries.addAll(room.broadcast());
            }
        }
        return deliveries;
    }

    // Foto de los directos activos, para GET /api/live
    public synchronized List<LiveSnapshot> activeSessions() {
        return rooms.values().stream()
                .filter(room -> room.live)
                .map(room -> new LiveSnapshot(
                        room.setlistId,
                        LiveMusician.from(room.leader),
                        room.leaderLeftAt == null,
                        room.songId,
                        room.startedAt,
                        room.musicians().size()))
                .toList();
    }

    private static List<Delivery> error(LiveConnection connection, String message) {
        return List.of(new Delivery(connection, new LiveError(message)));
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
