package com.ensayo.api.user;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    // Spring lee el nombre y escribe la consulta: los 10 primeros cuyo nombre CONTIENE el texto
    // (sin mirar mayúsculas), que NO sean yo, ordenados por nombre
    List<User> findTop10ByDisplayNameContainingIgnoreCaseAndIdNotOrderByDisplayNameAsc(
            String text, UUID excludedId);
}