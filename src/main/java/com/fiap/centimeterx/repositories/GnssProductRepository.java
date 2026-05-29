package com.fiap.centimeterx.repositories;

import com.fiap.centimeterx.domain.entities.BaseStation;
import com.fiap.centimeterx.domain.entities.GnssProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface GnssProductRepository extends JpaRepository<GnssProduct, UUID> {

    /** Produto mais recente de uma estação (por época); usado no cálculo da sessão. */
    Optional<GnssProduct> findFirstByBaseStationOrderByEpochDesc(BaseStation baseStation);
}
