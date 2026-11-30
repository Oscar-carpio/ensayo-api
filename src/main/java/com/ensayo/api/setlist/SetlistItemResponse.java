package com.ensayo.api.setlist;

import java.util.UUID;

public record SetlistItemResponse(UUID songId, int position, int semitones) {

    static SetlistItemResponse from(SetlistItem item) {
        return new SetlistItemResponse(item.getSongId(), item.getPosition(), item.getSemitones());
    }
}