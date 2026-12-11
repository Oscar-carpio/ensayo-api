package com.ensayo.api.notes;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SetlistNoteRepository extends JpaRepository<SetlistNote, UUID> {

    // Las 100 más recientes del setlist: de sobra para un tablón de ensayo
    List<SetlistNote> findTop100BySetlistIdOrderByCreatedAtDesc(UUID setlistId);

    // Busca la nota DENTRO de ese setlist: así no se puede borrar una nota de otro setlist
    Optional<SetlistNote> findByIdAndSetlistId(UUID id, UUID setlistId);
}