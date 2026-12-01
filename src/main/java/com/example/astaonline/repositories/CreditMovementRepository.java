package com.example.astaonline.repositories;

import com.example.astaonline.entities.CreditMovement;
import com.example.astaonline.entities.MovementType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface CreditMovementRepository extends JpaRepository<CreditMovement, Long> {

    List<CreditMovement> findByUtenteId(Long utenteId);

    Page<CreditMovement> findByUtenteIdOrderByDataOraDescIdDesc(Long utenteId, Pageable pageable);

    List<CreditMovement> findByAstaId(Long astaId);

    Optional<CreditMovement> findByRichiestaRicaricaId(Long richiestaRicaricaId);

    @Query("SELECT COALESCE(SUM(m.importo), 0) FROM CreditMovement m WHERE m.utente.id = :utenteId AND m.tipo = :tipo")
    BigDecimal sommaImportiPerUtenteETipo(@Param("utenteId") Long utenteId, @Param("tipo") MovementType tipo);
}