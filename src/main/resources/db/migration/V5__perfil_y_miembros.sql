-- 1) Perfil: un nombre visible para que otros músicos te encuentren
ALTER TABLE users ADD COLUMN display_name VARCHAR(60);
-- Las cuentas que ya existían reciben como nombre lo que hay antes de la @
UPDATE users SET display_name = split_part(email, '@', 1);
ALTER TABLE users ALTER COLUMN display_name SET NOT NULL;

-- 2) Funciones de cada usuario (puede tener varias: voz y guitarra, por ejemplo)
CREATE TABLE user_instruments (
                                  user_id    UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                  instrument VARCHAR(20) NOT NULL,
                                  PRIMARY KEY (user_id, instrument)
);

-- 3) Con quién se comparte cada setlist y qué puede hacer:
--    VIEWER = solo verlo, EDITOR = también cambiar orden, tonos, nombre y fecha
CREATE TABLE setlist_members (
                                 setlist_id UUID        NOT NULL REFERENCES setlists(id) ON DELETE CASCADE,
                                 user_id    UUID        NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                 role       VARCHAR(10) NOT NULL DEFAULT 'VIEWER',
                                 PRIMARY KEY (setlist_id, user_id)
);

-- "¿Qué setlists me han compartido?" busca por user_id: este índice lo hace rápido
CREATE INDEX idx_setlist_members_user ON setlist_members(user_id);