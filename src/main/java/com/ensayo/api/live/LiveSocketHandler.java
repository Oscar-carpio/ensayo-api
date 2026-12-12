package com.ensayo.api.live;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

// La "centralita": recibe los mensajes de texto de cada móvil, se los pasa al LiveRegistry
// y manda las respuestas. Traduce entre JSON y nuestros records.
@Component
public class LiveSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(LiveSocketHandler.class);
    // Si un móvil va lento, como mucho esperamos 5 s y guardamos 64 KB antes de cortarlo
    private static final int SEND_TIME_LIMIT_MS = 5_000;
    private static final int BUFFER_LIMIT_BYTES = 64 * 1024;

    private final LiveRegistry registry;
    private final JsonMapper json;
    // Por id de sesión WebSocket
    private final Map<String, SocketConnection> connections = new ConcurrentHashMap<>();

    public LiveSocketHandler(LiveRegistry registry, JsonMapper json) {
        this.registry = registry;
        this.json = json;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        SocketConnection connection = new SocketConnection(session);
        connections.put(session.getId(), connection);
        deliver(registry.join(setlistId(session), connection));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        SocketConnection connection = connections.get(session.getId());
        if (connection == null) {
            return;
        }
        LiveCommand command;
        try {
            command = json.readValue(message.getPayload(), LiveCommand.class);
        } catch (JacksonException e) {
            connection.send(new LiveError("Mensaje no válido"));
            return;
        }
        deliver(registry.handle(setlistId(session), connection, command));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        SocketConnection connection = connections.remove(session.getId());
        if (connection != null) {
            deliver(registry.leave(setlistId(session), connection));
        }
    }

    // Cada minuto: ¿algún líder lleva más de 10 minutos desconectado?
    @Scheduled(fixedRate = 60_000)
    public void expireAbandoned() {
        deliver(registry.expireAbandoned());
    }

    private void deliver(List<Delivery> deliveries) {
        deliveries.forEach(d -> d.to().send(d.event()));
    }

    private static UUID setlistId(WebSocketSession session) {
        return (UUID) session.getAttributes().get(LiveHandshakeInterceptor.SETLIST_ID);
    }

    // Adapta una sesión WebSocket de Spring a nuestra interfaz LiveConnection
    private final class SocketConnection implements LiveConnection {

        private final WebSocketSession session;
        private final LiveParticipant participant;

        SocketConnection(WebSocketSession raw) {
            // sendMessage NO se puede llamar desde dos hilos a la vez sobre la misma sesión.
            // El "decorador" pone los mensajes en cola y los manda de uno en uno
            this.session = new ConcurrentWebSocketSessionDecorator(raw, SEND_TIME_LIMIT_MS, BUFFER_LIMIT_BYTES);
            this.participant = (LiveParticipant) raw.getAttributes().get(LiveHandshakeInterceptor.PARTICIPANT);
        }

        @Override
        public String id() {
            return session.getId();
        }

        @Override
        public LiveParticipant participant() {
            return participant;
        }

        @Override
        public void send(LiveEvent event) {
            if (!session.isOpen()) {
                return;
            }
            try {
                session.sendMessage(new TextMessage(json.writeValueAsString(event)));
            } catch (IOException | RuntimeException e) {
                // Móvil que se fue sin despedirse: Spring cerrará la sesión y llamará a afterConnectionClosed
                log.debug("No se pudo enviar a {}: {}", session.getId(), e.getMessage());
            }
        }
    }
}
