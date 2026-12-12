package com.ensayo.api.live;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

// Enciende WebSocket y dice qué "centralita" atiende /ws/live.
// EnableScheduling: para la tarea de cada minuto (cerrar directos abandonados)
@Configuration
@EnableWebSocket
@EnableScheduling
public class LiveConfig implements WebSocketConfigurer {

    public static final String PATH = "/ws/live";

    private final LiveSocketHandler handler;
    private final LiveHandshakeInterceptor interceptor;

    public LiveConfig(LiveSocketHandler handler, LiveHandshakeInterceptor interceptor) {
        this.handler = handler;
        this.interceptor = interceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Sin setAllowedOrigins: la app Android no manda cabecera Origin, así que entra.
        // Una web de otro dominio (que sí la manda) queda fuera
        registry.addHandler(handler, PATH).addInterceptors(interceptor);
    }
}
