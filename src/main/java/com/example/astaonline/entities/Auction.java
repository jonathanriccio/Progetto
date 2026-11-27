package com.example.astaonline.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Data
public class Auction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titolo;

    @Column(length = 1000)
    private String descrizione;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal prezzoBase;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal prezzoCorrente;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal incrementoMinimo;

    @Column(nullable = false)
    private LocalDateTime dataCreazione;

    @Column(nullable = false)
    private LocalDateTime scadenzaIniziale;

    @Column(nullable = false)
    private LocalDateTime scadenza;

    @Column(nullable = false)
    private LocalDateTime scadenzaMassima;

    private LocalDateTime dataChiusura;

    private LocalDateTime dataAnnullamento;

    @Column(length = 500)
    private String motivazioneAnnullamento;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuctionStatus stato = AuctionStatus.APERTA;

    @Version
    private Long version;

    @ManyToOne
    @JoinColumn(name = "venditore_id", nullable = false)
    private User venditore;

    @ManyToOne
    @JoinColumn(name = "miglior_offerente_id")
    private User migliorOfferente;

    @ManyToOne
    @JoinColumn(name = "annullata_da_id")
    private User annullataDa;
}