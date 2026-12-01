package com.example.astaonline.repositories;

import com.example.astaonline.entities.RechargeRequest;
import com.example.astaonline.entities.RechargeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface RechargeRequestRepository extends JpaRepository<RechargeRequest, Long> {

    Page<RechargeRequest> findByUtenteIdOrderByDataRichiestaDescIdDesc(Long utenteId, Pageable pageable);

    Page<RechargeRequest> findByStatoOrderByDataRichiestaAscIdAsc(RechargeStatus stato, Pageable pageable);

    Page<RechargeRequest> findByStatoInOrderByDataDecisioneDescIdDesc(Collection<RechargeStatus> stati, Pageable pageable);
}
