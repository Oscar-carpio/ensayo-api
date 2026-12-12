package com.ensayo.api.live;

// Lo que el servidor manda a los móviles. Todos llevan "type" para que la app sepa qué es
public sealed interface LiveEvent permits LiveState, LiveError {

    String type();
}
