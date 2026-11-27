package com.example.astaonline.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Data;

import java.math.BigDecimal;

@Entity
@Table(name = "users")
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false,unique = true, length = 255)
    private String email;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal credito = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal creditoBloccato = BigDecimal.ZERO;

    @Version
    private Long version;

    public BigDecimal getCreditoDisponibile() {
        return credito.subtract(creditoBloccato);
    }
}

