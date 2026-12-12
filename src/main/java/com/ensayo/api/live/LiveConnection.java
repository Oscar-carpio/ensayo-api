package com.ensayo.api.live;

// Una conexión abierta (un móvil). La lógica del directo solo necesita esto:
// saber quién es y poder mandarle un mensaje. Así se puede probar sin WebSocket de verdad
public interface LiveConnection {

    // Id único de la conexión (un mismo usuario puede tener dos: móvil y tablet)
    String id();

    LiveParticipant participant();

    void send(LiveEvent event);
}
