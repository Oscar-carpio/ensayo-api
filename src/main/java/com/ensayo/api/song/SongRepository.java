package com.ensayo.api.song;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SongRepository extends JpaRepository<Song, UUID> {

    List<Song> findByOwnerIdAndDeletedFalseOrderByTitleAsc(UUID ownerId);

    // Para la sync: lo de este usuario cambiado después de "since" (borrados incluidos)
    List<Song> findByOwnerIdAndUpdatedAtGreaterThan(UUID ownerId, long since);

    // Para validar un setlist: cuántas de estas canciones son de verdad de este usuario
    long countByOwnerIdAndIdIn(UUID ownerId, Collection<UUID> ids);
}