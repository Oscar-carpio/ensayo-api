package com.ensayo.api.sharing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationRepository extends JpaRepository<Invitation, UUID> {

    // Las que me han mandado a mí, la más reciente primero
    List<Invitation> findByUserIdOrderByCreatedAtDesc(UUID userId);

    // Las pendientes de un setlist (para la lista de músicos del dueño)
    List<Invitation> findBySetlistId(UUID setlistId);

    Optional<Invitation> findBySetlistIdAndUserId(UUID setlistId, UUID userId);

    long countBySetlistId(UUID setlistId);
}