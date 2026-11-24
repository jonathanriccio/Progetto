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
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Data
public class CreditMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MovementType tipo;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal importo;

    @Column(nullable = false)
    private LocalDateTime dataOra;

    @ManyToOne
    @JoinColumn(name = "utente_id", nullable = false)
    private User utente;

    @ManyToOne
    @JoinColumn(name = "asta_id")
    private Auction asta;
}