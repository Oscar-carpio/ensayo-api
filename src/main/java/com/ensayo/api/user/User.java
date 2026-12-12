package com.ensayo.api.user;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 60)
    private String displayName;

    // Igual que las canciones de un setlist: una tablita aparte con una fila por instrumento.
    // EAGER porque casi siempre que mostramos un usuario mostramos también sus instrumentos.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_instruments", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "instrument", nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private Set<Instrument> instruments = new HashSet<>();

    @Column(nullable = false)
    private long createdAt;

    // Guía 25: perfil más completo. Los tres pueden ser null
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Avatar avatar;

    @Column(length = 160)
    private String bio;

    @Column(length = 60)
    private String city;

    protected User() {
    }

    public User(UUID id, String email, String passwordHash, String displayName, long createdAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.createdAt = createdAt;
    }

    // Constructor de antes: el nombre sale del email. Así los tests que ya tenías siguen compilando
    public User(UUID id, String email, String passwordHash, long createdAt) {
        this(id, email, passwordHash, defaultDisplayName(email), createdAt);
    }

    // "carpio@mail.com" -> "carpio"
    public static String defaultDisplayName(String email) {
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : email;
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Set<Instrument> getInstruments() {
        return instruments;
    }

    public void replaceInstruments(Set<Instrument> newInstruments) {
        instruments.clear();
        instruments.addAll(newInstruments);
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public Avatar getAvatar() {
        return avatar;
    }

    public void setAvatar(Avatar avatar) {
        this.avatar = avatar;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }
}