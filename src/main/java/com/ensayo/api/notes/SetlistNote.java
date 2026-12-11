package com.ensayo.api.notes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

// Una nota del tablón de un setlist: "Ojo, en el puente baja medio tono" — Lidia, 11 dic
@Entity
@Table(name = "setlist_notes")
public class SetlistNote {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID setlistId;

    @Column(nullable = false)
    private UUID authorId;

    @Column(nullable = false, length = 1000)
    private String text;

    @Column(nullable = false)
    private long createdAt;

    protected SetlistNote() {
    }

    public SetlistNote(UUID setlistId, UUID authorId, String text, long createdAt) {
        this.id = UUID.randomUUID();
        this.setlistId = setlistId;
        this.authorId = authorId;
        this.text = text;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSetlistId() {
        return setlistId;
    }

    public UUID getAuthorId() {
        return authorId;
    }

    public String getText() {
        return text;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}