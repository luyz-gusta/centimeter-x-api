package com.fiap.centimeterx.repositories;

import com.fiap.centimeterx.domain.entities.Occurrence;
import com.fiap.centimeterx.domain.entities.OccurrenceType;
import com.fiap.centimeterx.domain.entities.Rover;
import com.fiap.centimeterx.domain.entities.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OccurrenceRepository extends JpaRepository<Occurrence, UUID> {

    Optional<Occurrence> findByIdAndRover_Owner(UUID id, User owner);

    /** Histórico do usuário com filtros opcionais por rover e tipo. */
    @Query("""
            SELECT o FROM Occurrence o
            WHERE o.rover.owner = :owner
              AND (:roverId IS NULL OR o.rover.id = :roverId)
              AND (:type IS NULL OR o.type = :type)
            """)
    Page<Occurrence> search(@Param("owner") User owner,
                            @Param("roverId") UUID roverId,
                            @Param("type") OccurrenceType type,
                            Pageable pageable);

    long countByRover_OwnerAndCreatedAtAfter(User owner, OffsetDateTime since);

    void deleteByRover(Rover rover);
}
