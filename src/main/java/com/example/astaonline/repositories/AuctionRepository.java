package com.example.astaonline.repositories;

import com.example.astaonline.entities.Auction;
import com.example.astaonline.entities.AuctionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    List<Auction> findByStato(AuctionStatus stato);

    Page<Auction> findByStato(AuctionStatus stato, Pageable pageable);

    Page<Auction> findByVenditoreId(Long venditoreId, Pageable pageable);

    Page<Auction> findByMigliorOfferenteIdAndStato(Long utenteId, AuctionStatus stato, Pageable pageable);

    @Query("SELECT a FROM Auction a WHERE " +
            "(:titolo IS NULL OR LOWER(a.titolo) LIKE LOWER(CONCAT('%', :titolo, '%'))) AND " +
            "(:stato IS NULL OR a.stato = :stato)")
    Page<Auction> cercaAste(@Param("titolo") String titolo, @Param("stato") AuctionStatus stato, Pageable pageable);

    @Query("SELECT a FROM Auction a WHERE EXISTS " +
            "(SELECT b.id FROM Bid b WHERE b.asta = a AND b.utente.id = :utenteId)")
    Page<Auction> findAstePartecipate(@Param("utenteId") Long utenteId, Pageable pageable);

    @Query("SELECT a.id FROM Auction a WHERE a.stato = :stato AND a.scadenza <= :adesso ORDER BY a.scadenza ASC, a.id ASC")
    List<Long> findIdAsteScadute(@Param("stato") AuctionStatus stato, @Param("adesso") LocalDateTime adesso);
}