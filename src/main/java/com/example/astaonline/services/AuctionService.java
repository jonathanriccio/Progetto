package com.example.astaonline.services;

import com.example.astaonline.entities.Auction;
import com.example.astaonline.entities.AuctionStatus;
import com.example.astaonline.entities.User;
import com.example.astaonline.exception.DatiNonValidiException;
import com.example.astaonline.exception.RisorsaNonTrovataException;
import com.example.astaonline.repositories.AuctionRepository;
import com.example.astaonline.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
public class AuctionService {

    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;
    private final int estensioneMassimaSecondi;
    private static final BigDecimal MAX_IMPORTO =
            new BigDecimal("9999999999.99");

    public AuctionService(
            AuctionRepository auctionRepository,
            UserRepository userRepository,
            @Value("${asta.anti-sniping.estensione-massima-secondi}")
            int estensioneMassimaSecondi) {

        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;

        if (estensioneMassimaSecondi <= 0) {
            throw new IllegalArgumentException("Estensione massima non valida");
        }

        this.estensioneMassimaSecondi = estensioneMassimaSecondi;
    }

    @Transactional
    public Auction creaAsta(Auction nuova) {
        if (nuova == null) {
            throw new DatiNonValidiException("I dati dell'asta sono obbligatori");
        }
        if (nuova.getTitolo() == null || nuova.getTitolo().isBlank()) {
            throw new DatiNonValidiException("Il titolo è obbligatorio");
        }
        if (nuova.getTitolo().length() > 150) {
            throw new DatiNonValidiException("Il titolo non può superare 150 caratteri");
        }
        if (nuova.getDescrizione() != null && nuova.getDescrizione().length() > 1000) {
            throw new DatiNonValidiException("La descrizione non può superare 1000 caratteri");
        }

        verificaImporto(nuova.getPrezzoBase(), "Prezzo base");
        verificaImporto(nuova.getIncrementoMinimo(), "Incremento minimo");

        if (nuova.getScadenza() == null) {
            throw new DatiNonValidiException("La scadenza è obbligatoria");
        }
        if (nuova.getVenditore() == null || nuova.getVenditore().getId() == null) {
            throw new DatiNonValidiException("Il venditore è obbligatorio");
        }

        User venditore = userRepository.findById(nuova.getVenditore().getId()).orElseThrow(
                () -> new RisorsaNonTrovataException("Utente non trovato: "+ nuova.getVenditore().getId()));

        LocalDateTime adesso = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        LocalDateTime scadenzaIniziale = nuova.getScadenza().truncatedTo(ChronoUnit.MICROS);

        if (!scadenzaIniziale.isAfter(adesso)) {
            throw new DatiNonValidiException("La scadenza deve essere nel futuro");
        }

        LocalDateTime limiteDatabase = LocalDateTime.of(
                9999, 12, 31, 23, 59, 59, 999999000);

        if (scadenzaIniziale.isAfter(limiteDatabase.minusSeconds(estensioneMassimaSecondi))) {
            throw new DatiNonValidiException("Scadenza troppo lontana");
        }

        Auction asta = new Auction();

        asta.setTitolo(nuova.getTitolo());
        asta.setDescrizione(nuova.getDescrizione());

        asta.setPrezzoBase(nuova.getPrezzoBase().setScale(2));
        asta.setPrezzoCorrente(nuova.getPrezzoBase().setScale(2));
        asta.setIncrementoMinimo(nuova.getIncrementoMinimo().setScale(2));

        asta.setVenditore(venditore);
        asta.setMigliorOfferente(null);
        asta.setStato(AuctionStatus.APERTA);

        asta.setDataCreazione(adesso);
        asta.setScadenzaIniziale(scadenzaIniziale);
        asta.setScadenza(scadenzaIniziale);
        asta.setScadenzaMassima(scadenzaIniziale.plusSeconds(estensioneMassimaSecondi));

        return auctionRepository.save(asta);
    }

    @Transactional(readOnly = true)
    public Auction trovaAsta(Long id) {
        return auctionRepository.findById(id).orElseThrow(
                () -> new RisorsaNonTrovataException("Asta non trovata: " + id));
    }

    private void verificaImporto(BigDecimal importo, String nomeCampo) {
        if (importo == null || importo.signum() <= 0) {
            throw new DatiNonValidiException(nomeCampo + ": deve essere positivo");
        }
        if (importo.compareTo(MAX_IMPORTO) > 0) {
            throw new DatiNonValidiException(nomeCampo + ": importo troppo elevato");
        }
        if (importo.stripTrailingZeros().scale() > 2) {
            throw new DatiNonValidiException(nomeCampo + ": massimo due cifre decimali");
        }
    }
}
