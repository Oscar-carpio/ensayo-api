-- 1) Invitaciones pendientes: el dueño invita y el músico acepta o rechaza.
--    Al aceptar, la fila se borra de aquí y pasa a setlist_members.
CREATE TABLE setlist_invitations (
                                     id         UUID        PRIMARY KEY,
                                     setlist_id UUID        NOT NULL REFERENCES setlists(id) ON DELETE CASCADE,
                                     user_id    UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                     role       VARCHAR(10) NOT NULL DEFAULT 'VIEWER',
                                     created_at BIGINT      NOT NULL,
    -- Como mucho una invitación por músico y setlist
                                     CONSTRAINT uq_invitation_setlist_user UNIQUE (setlist_id, user_id)
);

-- "¿Qué invitaciones tengo?" busca por user_id
CREATE INDEX idx_invitations_user ON setlist_invitations(user_id);

-- 2) Notas de grupo: el tablón de cada setlist, con autor y fecha
CREATE TABLE setlist_notes (
                               id         UUID          PRIMARY KEY,
                               setlist_id UUID          NOT NULL REFERENCES setlists(id) ON DELETE CASCADE,
                               author_id  UUID          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                               text       VARCHAR(1000) NOT NULL,
                               created_at BIGINT        NOT NULL
);

-- Las notas siempre se piden "las de este setlist, de la más nueva a la más vieja"
CREATE INDEX idx_notes_setlist_created ON setlist_notes(setlist_id, created_at);