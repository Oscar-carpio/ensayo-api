package com.ensayo.api.live;

// Algo que pediste no se puede hacer. Solo le llega a quien lo pidió
public record LiveError(String type, String message) implements LiveEvent {

    public static final String TYPE = "ERROR";

    public LiveError(String message) {
        this(TYPE, message);
    }
}
