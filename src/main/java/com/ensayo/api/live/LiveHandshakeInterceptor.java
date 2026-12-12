package com.ensayo.api.live;

import java.security.Principal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

// El "apretón de manos" (handshake) es una petición HTTP normal que dice "pasemos a WebSocket".
// Spring Security ya ha comprobado el token (Authorization: Bearer ...) antes de llegar aquí.
// Nosotros miramos de qué setlist se trata y si este usuario puede entrar.
@Component
public class LiveHandshakeInterceptor implements HandshakeInterceptor {

    static final String SETLIST_ID = "setlistId";
    static final String PARTICIPANT = "participant";

    private final LiveAccess access;

    public LiveHandshakeInterceptor(LiveAccess access) {
        this.access = access;
    }

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes
    ) {
        Principal principal = request.getPrincipal();
        if (principal == null) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        Optional<UUID> setlistId = parseUuid(UriComponentsBuilder.fromUri(request.getURI())
                .build().getQueryParams().getFirst(SETLIST_ID));
        if (setlistId.isEmpty()) {
            response.setStatusCode(HttpStatus.BAD_REQUEST);
            return false;
        }
        // El "name" del token es el subject: el id del usuario
        UUID userId = UUID.fromString(principal.getName());
        Optional<LiveParticipant> participant = access.participant(userId, setlistId.get());
        if (participant.isEmpty()) {
            response.setStatusCode(HttpStatus.NOT_FOUND);
            return false;
        }
        // Lo que guardemos aquí lo tendremos luego en session.getAttributes()
        attributes.put(SETLIST_ID, setlistId.get());
        attributes.put(PARTICIPANT, participant.get());
        return true;
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception
    ) {
        // Nada que hacer
    }

    private static Optional<UUID> parseUuid(String text) {
        try {
            return text == null ? Optional.empty() : Optional.of(UUID.fromString(text));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
