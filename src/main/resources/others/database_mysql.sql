CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    email VARCHAR(255) NOT NULL,
    credito DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    credito_bloccato DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_credito CHECK (credito >= 0),
    CONSTRAINT ck_users_credito_bloccato CHECK (credito_bloccato >= 0),
    CONSTRAINT ck_users_credito_disponibile CHECK (credito_bloccato <= credito)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE auction (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    titolo VARCHAR(150) NOT NULL,
    descrizione VARCHAR(1000),
    prezzo_base DECIMAL(12,2) NOT NULL,
    prezzo_corrente DECIMAL(12,2) NOT NULL,
    incremento_minimo DECIMAL(12,2) NOT NULL,
    stato ENUM('APERTA', 'CHIUSA', 'ANNULLATA') NOT NULL,
    data_creazione DATETIME(6) NOT NULL,
    scadenza_iniziale DATETIME(6) NOT NULL,
    scadenza DATETIME(6) NOT NULL,
    scadenza_massima DATETIME(6) NOT NULL,
    data_chiusura DATETIME(6),
    data_annullamento DATETIME(6),
    motivazione_annullamento VARCHAR(500),
    venditore_id BIGINT NOT NULL,
    miglior_offerente_id BIGINT,
    annullata_da_id BIGINT,
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_auction_venditore FOREIGN KEY (venditore_id) REFERENCES users (id),
    CONSTRAINT fk_auction_miglior_offerente FOREIGN KEY (miglior_offerente_id) REFERENCES users (id),
    CONSTRAINT fk_auction_annullata_da FOREIGN KEY (annullata_da_id) REFERENCES users (id),

    CONSTRAINT ck_auction_prezzo_base CHECK (prezzo_base > 0),
    CONSTRAINT ck_auction_incremento CHECK (incremento_minimo > 0),
    CONSTRAINT ck_auction_prezzo_corrente CHECK (prezzo_corrente >= prezzo_base),
    CONSTRAINT ck_auction_senza_offerte CHECK (miglior_offerente_id IS NOT NULL OR prezzo_corrente = prezzo_base),
    CONSTRAINT ck_auction_offerente CHECK (miglior_offerente_id IS NULL OR miglior_offerente_id <> venditore_id),
    CONSTRAINT ck_auction_creazione CHECK (data_creazione < scadenza_iniziale),
    CONSTRAINT ck_auction_scadenza CHECK (scadenza_iniziale <= scadenza AND scadenza <= scadenza_massima),
    CONSTRAINT ck_auction_stato CHECK (
        (stato = 'APERTA'
            AND data_chiusura IS NULL
            AND data_annullamento IS NULL
            AND annullata_da_id IS NULL
            AND motivazione_annullamento IS NULL)
            OR
            (stato = 'CHIUSA'
            AND data_chiusura IS NOT NULL
            AND data_chiusura >= scadenza
            AND data_annullamento IS NULL
            AND annullata_da_id IS NULL
            AND motivazione_annullamento IS NULL) OR
            (stato = 'ANNULLATA'
            AND data_chiusura IS NULL
            AND data_annullamento IS NOT NULL
            AND data_annullamento >= data_creazione
            AND data_annullamento < scadenza
            AND annullata_da_id IS NOT NULL)),
    CONSTRAINT ck_auction_motivazione CHECK (
        stato <> 'ANNULLATA'
        OR annullata_da_id = venditore_id
        OR (motivazione_annullamento IS NOT NULL AND CHAR_LENGTH(TRIM(motivazione_annullamento)) > 0)),

    INDEX idx_auction_stato_scadenza (stato, scadenza),
    INDEX idx_auction_venditore_stato (venditore_id, stato),
    INDEX idx_auction_offerente_stato (miglior_offerente_id, stato)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE bid (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    importo DECIMAL(12,2) NOT NULL,
    data_ora DATETIME(6) NOT NULL,
    utente_id BIGINT NOT NULL,
    asta_id BIGINT NOT NULL,

    CONSTRAINT fk_bid_utente FOREIGN KEY (utente_id) REFERENCES users (id),
    CONSTRAINT fk_bid_asta FOREIGN KEY (asta_id) REFERENCES auction (id),
    CONSTRAINT ck_bid_importo CHECK (importo > 0),

    INDEX idx_bid_asta_importo (asta_id, importo),
    INDEX idx_bid_asta_data (asta_id, data_ora),
    INDEX idx_bid_utente_asta (utente_id, asta_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE recharge_request (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    importo DECIMAL(12,2) NOT NULL,
    stato ENUM('IN_ATTESA', 'APPROVATA', 'RIFIUTATA') NOT NULL,
    data_richiesta DATETIME(6) NOT NULL,
    data_decisione DATETIME(6),
    motivazione_rifiuto VARCHAR(500),
    utente_id BIGINT NOT NULL,
    amministratore_id BIGINT,
    version BIGINT NOT NULL DEFAULT 0,

    CONSTRAINT fk_recharge_utente FOREIGN KEY (utente_id) REFERENCES users (id),
    CONSTRAINT fk_recharge_admin FOREIGN KEY (amministratore_id) REFERENCES users (id),
    CONSTRAINT ck_recharge_importo CHECK (importo > 0),
    CONSTRAINT ck_recharge_data CHECK (data_decisione IS NULL OR data_decisione >= data_richiesta),
    CONSTRAINT ck_recharge_attori CHECK (amministratore_id IS NULL OR amministratore_id <> utente_id),
    CONSTRAINT ck_recharge_stato CHECK (
        (stato = 'IN_ATTESA'
            AND data_decisione IS NULL
            AND amministratore_id IS NULL
            AND motivazione_rifiuto IS NULL) OR
        (stato = 'APPROVATA'
            AND data_decisione IS NOT NULL
            AND amministratore_id IS NOT NULL
            AND motivazione_rifiuto IS NULL) OR
        (stato = 'RIFIUTATA'
            AND data_decisione IS NOT NULL
            AND amministratore_id IS NOT NULL
            AND motivazione_rifiuto IS NOT NULL
            AND CHAR_LENGTH(TRIM(motivazione_rifiuto)) > 0)),

    INDEX idx_recharge_stato_data (stato, data_richiesta),
    INDEX idx_recharge_utente_data (utente_id, data_richiesta)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE credit_movement (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    tipo ENUM('RICARICA', 'BLOCCO', 'SBLOCCO', 'ADDEBITO', 'ACCREDITO') NOT NULL,
    importo DECIMAL(12,2) NOT NULL,
    data_ora DATETIME(6) NOT NULL,
    utente_id BIGINT NOT NULL,
    asta_id BIGINT,
    richiesta_ricarica_id BIGINT,

    CONSTRAINT fk_movement_utente FOREIGN KEY (utente_id) REFERENCES users (id),
    CONSTRAINT fk_movement_asta FOREIGN KEY (asta_id) REFERENCES auction (id),
    CONSTRAINT fk_movement_recharge FOREIGN KEY (richiesta_ricarica_id) REFERENCES recharge_request (id),
    CONSTRAINT uq_movement_recharge UNIQUE (richiesta_ricarica_id),
    CONSTRAINT ck_movement_importo CHECK (importo > 0),
    CONSTRAINT ck_movement_origine CHECK (
        (tipo = 'RICARICA'
            AND richiesta_ricarica_id IS NOT NULL
            AND asta_id IS NULL) OR
        (tipo IN ('BLOCCO', 'SBLOCCO', 'ADDEBITO', 'ACCREDITO')
            AND richiesta_ricarica_id IS NULL
            AND asta_id IS NOT NULL)),

    INDEX idx_movement_utente_data (utente_id, data_ora),
    INDEX idx_movement_asta_tipo (asta_id, tipo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
