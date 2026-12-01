package com.example.astaonline.repositories;

import com.example.astaonline.entities.Bid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {

    List<Bid> findByAstaIdOrderByImportoDesc(Long astaId);

    Page<Bid> findByAstaIdOrderByDataOraDescIdDesc(Long astaId, Pageable pageable);

    boolean existsByAstaId(Long astaId);
}