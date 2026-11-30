package com.ensayo.api.setlist;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SetlistRepository extends JpaRepository<Setlist, UUID> {

    List<Setlist> findByOwnerIdAndDeletedFalseOrderByNameAsc(UUID ownerId);

    List<Setlist> findByOwnerIdAndUpdatedAtGreaterThan(UUID ownerId, long since);
}