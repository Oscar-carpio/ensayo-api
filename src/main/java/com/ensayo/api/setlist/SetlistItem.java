package com.ensayo.api.setlist;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;

// @Embeddable: no es una tabla con vida propia, es "un trozo" de Setlist
@Embeddable
public class SetlistItem {

    @Column(nullable = false)
    private UUID songId;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private int semitones;

    protected SetlistItem() {
    }

    public SetlistItem(UUID songId, int position, int semitones) {
        this.songId = songId;
        this.position = position;
        this.semitones = semitones;
    }

    public UUID getSongId() {
        return songId;
    }

    public int getPosition() {
        return position;
    }

    public int getSemitones() {
        return semitones;
    }
}