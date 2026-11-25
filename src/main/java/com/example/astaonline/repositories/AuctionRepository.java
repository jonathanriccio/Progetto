package com.example.astaonline.repositories;

import com.example.astaonline.entities.Auction;
import com.example.astaonline.entities.AuctionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    List<Auction> findByStato(AuctionStatus stato);
}