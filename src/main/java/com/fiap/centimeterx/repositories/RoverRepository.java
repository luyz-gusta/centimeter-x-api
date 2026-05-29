package com.fiap.centimeterx.repositories;

import com.fiap.centimeterx.domain.entities.Rover;
import com.fiap.centimeterx.domain.entities.RoverStatus;
import com.fiap.centimeterx.domain.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Acesso a rovers sempre filtrado pelo dono (anti-IDOR): nunca se consulta por id
 * isolado para retornar ao cliente; usa-se sempre {@code ...AndOwner}.
 */
@Repository
public interface RoverRepository extends JpaRepository<Rover, UUID> {

    Page<Rover> findByOwner(User owner, Pageable pageable);

    Page<Rover> findByOwnerAndNameContainingIgnoreCase(User owner, String name, Pageable pageable);

    Optional<Rover> findByIdAndOwner(UUID id, User owner);

    long countByOwner(User owner);

    long countByOwnerAndStatus(User owner, RoverStatus status);
}
