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
public class RechargeRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal importo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RechargeStatus stato = RechargeStatus.IN_ATTESA;

    @Column(nullable = false)
    private LocalDateTime dataRichiesta;

    private LocalDateTime dataDecisione;

    @Column(length = 500)
    private String motivazioneRifiuto;

    @Version
    private Long version;

    @ManyToOne
    @JoinColumn(name = "utente_id", nullable = false)
    private User utente;

    @ManyToOne
    @JoinColumn(name = "amministratore_id")
    private User amministratore;
}