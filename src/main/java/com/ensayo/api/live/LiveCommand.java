package com.ensayo.api.live;

// Lo que manda el móvil: {"type":"START","songId":"..."}, {"type":"GOTO","songId":"..."}, {"type":"END"}
public record LiveCommand(String type, String songId) {

    public static final String START = "START";
    public static final String GOTO = "GOTO";
    public static final String END = "END";
}
