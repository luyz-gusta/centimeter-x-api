package com.fiap.centimeterx.repositories;

import com.fiap.centimeterx.domain.entities.CorrectionSession;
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
public interface CorrectionSessionRepository extends JpaRepository<CorrectionSession, UUID> {

    /** Última sessão de um rover (para lastAccuracyCm/lastSessionAt e distância). */
    Optional<CorrectionSession> findFirstByRoverOrderByStartedAtDesc(Rover rover);

    /** Última sessão do usuário (dashboard). */
    Optional<CorrectionSession> findFirstByRover_OwnerOrderByStartedAtDesc(User owner);

    /** Sessão por id, sempre filtrada pelo dono (anti-IDOR). */
    Optional<CorrectionSession> findByIdAndRover_Owner(UUID id, User owner);

    /**
     * Histórico do usuário com filtros opcionais por rover e intervalo de datas.
     * Usa JOIN FETCH (associações to-one) para evitar N+1 ao montar o DTO.
     */
    @Query(value = """
            SELECT s FROM CorrectionSession s
            JOIN FETCH s.rover r
            JOIN FETCH s.baseStation b
            WHERE r.owner = :owner
              AND (:roverId IS NULL OR r.id = :roverId)
              AND (:from IS NULL OR s.startedAt >= :from)
              AND (:to IS NULL OR s.startedAt <= :to)
            """,
            countQuery = """
            SELECT count(s) FROM CorrectionSession s
            WHERE s.rover.owner = :owner
              AND (:roverId IS NULL OR s.rover.id = :roverId)
              AND (:from IS NULL OR s.startedAt >= :from)
              AND (:to IS NULL OR s.startedAt <= :to)
            """)
    Page<CorrectionSession> search(@Param("owner") User owner,
                                   @Param("roverId") UUID roverId,
                                   @Param("from") OffsetDateTime from,
                                   @Param("to") OffsetDateTime to,
                                   Pageable pageable);

    void deleteByRover(Rover rover);
}
