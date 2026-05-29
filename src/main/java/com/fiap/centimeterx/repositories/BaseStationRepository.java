package com.fiap.centimeterx.repositories;

import com.fiap.centimeterx.domain.entities.BaseStation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface BaseStationRepository extends JpaRepository<BaseStation, UUID> {

    Optional<BaseStation> findByCode(String code);

    long countByOnlineTrue();
}
