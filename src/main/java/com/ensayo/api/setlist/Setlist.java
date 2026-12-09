package com.ensayo.api.setlist;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapKeyColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "setlists")
public class Setlist {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(name = "event_date")
    private Long date;

    @Column(nullable = false)
    private long createdAt;

    @Column(nullable = false)
    private long updatedAt;

    @Column(nullable = false)
    private boolean deleted;

    // Las canciones viven en la tabla setlist_songs, siempre ordenadas por posición
    @ElementCollection
    @CollectionTable(name = "setlist_songs", joinColumns = @JoinColumn(name = "setlist_id"))
    @OrderBy("position")
    private List<SetlistItem> items = new ArrayList<>();

    // Músicos con los que se comparte y su rol. Tabla setlist_members:
    // la clave del Map es la columna user_id y el valor la columna role.
    // El PUT del setlist no lo toca: compartir va por sus propios endpoints.
    @ElementCollection
    @CollectionTable(name = "setlist_members", joinColumns = @JoinColumn(name = "setlist_id"))
    @MapKeyColumn(name = "user_id")
    @Column(name = "role", nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private Map<UUID, MemberRole> members = new HashMap<>();

    protected Setlist() {
    }

    public Setlist(UUID id, UUID ownerId) {
        this.id = id;
        this.ownerId = ownerId;
    }

    // Cambia todas las canciones de golpe: Hibernate borra las filas viejas e inserta las nuevas
    public void replaceItems(List<SetlistItem> newItems) {
        items.clear();
        items.addAll(newItems);
    }

    public UUID getId() {
        return id;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getDate() {
        return date;
    }

    public void setDate(Long date) {
        this.date = date;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public List<SetlistItem> getItems() {
        return items;
    }

    public Map<UUID, MemberRole> getMembers() {
        return members;
    }
}