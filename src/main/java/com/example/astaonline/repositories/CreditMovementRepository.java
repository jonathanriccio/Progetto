package com.example.astaonline.repositories;

import com.example.astaonline.entities.CreditMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CreditMovementRepository extends JpaRepository<CreditMovement, Long> {

    List<CreditMovement> findByUtenteId(Long utenteId);
}