CREATE TABLE setlists (
                          id          UUID         PRIMARY KEY,
                          owner_id    UUID         NOT NULL REFERENCES users(id),
                          name        VARCHAR(200) NOT NULL,
                          event_date  BIGINT,
                          created_at  BIGINT       NOT NULL,
                          updated_at  BIGINT       NOT NULL,
                          deleted     BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE setlist_songs (
                               setlist_id  UUID    NOT NULL REFERENCES setlists(id) ON DELETE CASCADE,
                               song_id     UUID    NOT NULL REFERENCES songs(id),
                               position    INTEGER NOT NULL,
                               semitones   INTEGER NOT NULL DEFAULT 0,
                               PRIMARY KEY (setlist_id, song_id)
);

-- La sync pregunta "lo de este usuario cambiado después de X": estos índices lo hacen rápido
CREATE INDEX idx_setlists_owner_updated ON setlists(owner_id, updated_at);
CREATE INDEX idx_songs_owner_updated ON songs(owner_id, updated_at);