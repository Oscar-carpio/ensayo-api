package com.ensayo.api.setlist;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SetlistRepository extends JpaRepository<Setlist, UUID> {

    List<Setlist> findByOwnerIdAndDeletedFalseOrderByNameAsc(UUID ownerId);

    List<Setlist> findByOwnerIdAndUpdatedAtGreaterThan(UUID ownerId, long since);

    // JPQL: "dame los setlists (no borrados) en cuya lista de miembros estoy yo".
    // members es un Map: key(member) es el user_id de cada fila
    @Query("""
            select s from Setlist s join s.members member
            where key(member) = :userId and s.deleted = false
            order by s.name
            """)
    List<Setlist> findSharedWith(@Param("userId") UUID userId);
}