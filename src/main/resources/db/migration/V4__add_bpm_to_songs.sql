-- Las canciones de la app Android tienen tempo (bpm); el servidor también lo guarda
ALTER TABLE songs ADD COLUMN bpm INTEGER;