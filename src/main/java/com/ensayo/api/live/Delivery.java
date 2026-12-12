package com.ensayo.api.live;

// "Manda este mensaje a esta conexión". El registro solo DECIDE qué mandar;
// el envío de verdad lo hace el handler, fuera del synchronized
public record Delivery(LiveConnection to, LiveEvent event) {
}
