package com.ensayo.api.sharing;

import com.ensayo.api.setlist.MemberRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

// Una invitación PENDIENTE para entrar a un setlist. Cuando el músico la acepta,
// se borra y el músico pasa a la tabla setlist_members con este mismo rol.
@Entity
@Table(name = "setlist_invitations")
public class Invitation {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID setlistId;

    // El músico invitado
    @Column(nullable = false)
    private UUID userId;

    @Column(nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private MemberRole role;

    @Column(nullable = false)
    private long createdAt;

    protected Invitation() {
    }

    public Invitation(UUID setlistId, UUID userId, MemberRole role, long createdAt) {
        this.id = UUID.randomUUID();
        this.setlistId = setlistId;
        this.userId = userId;
        this.role = role;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSetlistId() {
        return setlistId;
    }

    public UUID getUserId() {
        return userId;
    }

    public MemberRole getRole() {
        return role;
    }

    public void setRole(MemberRole role) {
        this.role = role;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}