package com.example.astaonline.repositories;

import com.example.astaonline.entities.Bid;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BidRepository extends JpaRepository<Bid, Long> {

    List<Bid> findByAstaIdOrderByImportoDesc(Long astaId);
}