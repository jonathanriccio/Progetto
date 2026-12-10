package com.example.astaonline.services;

import com.example.astaonline.entities.Auction;
import com.example.astaonline.entities.AuctionStatus;
import com.example.astaonline.entities.Bid;
import com.example.astaonline.entities.CreditMovement;
import com.example.astaonline.entities.MovementType;
import com.example.astaonline.entities.User;
import com.example.astaonline.exception.AstaNonApertaException;
import com.example.astaonline.exception.CreditoInsufficienteException;
import com.example.astaonline.exception.DatiNonValidiException;
import com.example.astaonline.exception.OffertaTroppoBassaException;
import com.example.astaonline.exception.RisorsaNonTrovataException;
import com.example.astaonline.exception.VenditoreNonPuoOffrireException;
import com.example.astaonline.repositories.AuctionRepository;
import com.example.astaonline.repositories.BidRepository;
import com.example.astaonline.repositories.CreditMovementRepository;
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
    private final BidRepository bidRepository;
    private final CreditMovementRepository creditMovementRepository;
    private final int estensioneMassimaSecondi;
    private static final int FINESTRA_ANTI_SNIPING = 30;
    private static final int ESTENSIONE_ANTI_SNIPING = 30;


    private static final BigDecimal MAX_IMPORTO =
            new BigDecimal("9999999999.99");


    public AuctionService(
            AuctionRepository auctionRepository,
            UserRepository userRepository,
            BidRepository bidRepository,
            CreditMovementRepository creditMovementRepository,
            @Value("${asta.anti-sniping.estensione-massima-secondi}")
            int estensioneMassimaSecondi) {

        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;
        this.bidRepository = bidRepository;
        this.creditMovementRepository = creditMovementRepository;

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

    @Transactional
    public Bid placeBid(Long auctionId, Long userId, BigDecimal importo) {

        verificaImporto(importo, "Importo offerta");

        importo = importo.setScale(2);

        if (auctionId == null || userId == null) {
            throw new DatiNonValidiException("Identificativi obbligatori");
        }

        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new RisorsaNonTrovataException(
                        "Asta non trovata: " + auctionId));

        User offerente = userRepository.findById(userId)
                .orElseThrow(() -> new RisorsaNonTrovataException(
                        "Utente non trovato: " + userId));

        // 1. Verifica stato e scadenza dell'asta
        LocalDateTime adesso = LocalDateTime.now(ZoneOffset.UTC)
                .truncatedTo(ChronoUnit.MICROS);

        if (auction.getStato() != AuctionStatus.APERTA ||
                !adesso.isBefore(auction.getScadenza())) {
            throw new AstaNonApertaException("L'asta non è aperta: " + auctionId);
        }

        // 2. Il venditore non può offrire sulla propria asta
        if (auction.getVenditore().getId().equals(offerente.getId())) {
            throw new VenditoreNonPuoOffrireException(
                    "Il venditore non può offrire sulla propria asta");
        }

        User precedente = auction.getMigliorOfferente();

        BigDecimal prezzoPrecedente = auction.getPrezzoCorrente();

        // 3. Calcolo dell'offerta minima
        BigDecimal minimo;

        if (precedente == null) {
            minimo = auction.getPrezzoBase();
        } else {
            minimo = prezzoPrecedente.add(auction.getIncrementoMinimo());
        }

        if (importo.compareTo(minimo) < 0) {
            throw new OffertaTroppoBassaException(
                    "Offerta troppo bassa, minimo: " + minimo);
        }

        // 4. Verifica del credito disponibile
        BigDecimal disponibile = offerente.getCreditoDisponibile();

        boolean stessoOfferente = precedente != null &&
                precedente.getId().equals(offerente.getId());

        if (stessoOfferente) {
            disponibile = disponibile.add(prezzoPrecedente);
        }

        if (disponibile.compareTo(importo) < 0) {
            throw new CreditoInsufficienteException(
                    "Credito insufficiente, disponibile: " + disponibile);
        }

        // 5. Ultimo controllo temporale prima delle modifiche
        adesso = LocalDateTime.now(ZoneOffset.UTC)
                .truncatedTo(ChronoUnit.MICROS);

        if (!adesso.isBefore(auction.getScadenza())) {
            throw new AstaNonApertaException("L'asta è scaduta: " + auctionId);
        }

        // 6. Sblocco del credito del precedente miglior offerente
        if (precedente != null) {
            precedente.setCreditoBloccato(
                    precedente.getCreditoBloccato().subtract(prezzoPrecedente));

            registraMovimento(precedente, auction,
                    MovementType.SBLOCCO, prezzoPrecedente, adesso);
        }

        // 7. Blocco del credito del nuovo miglior offerente
        offerente.setCreditoBloccato(
                offerente.getCreditoBloccato().add(importo));

        registraMovimento(offerente, auction,
                MovementType.BLOCCO, importo, adesso);

        // 8. Aggiornamento dell'asta
        auction.setPrezzoCorrente(importo);
        auction.setMigliorOfferente(offerente);

        // 9. Applicazione dell'anti-sniping
        applicaAntiSniping(auction, adesso);

        // 10. Registrazione dell'offerta
        Bid bid = new Bid();
        bid.setImporto(importo);
        bid.setDataOra(adesso);
        bid.setUtente(offerente);
        bid.setAsta(auction);

        return bidRepository.save(bid);
    }


    @Transactional
    public boolean closeAuction(Long auctionId) {

        if (auctionId == null) {
            throw new DatiNonValidiException("Identificativo asta obbligatorio");
        }

        Auction asta = auctionRepository.findById(auctionId).orElseThrow(
                () -> new RisorsaNonTrovataException("Asta non trovata: " + auctionId));

        // 1. Verifica dello stato
        if (asta.getStato() != AuctionStatus.APERTA) {
            return false;
        }

        // 2. Verifica della scadenza effettiva
        LocalDateTime adesso = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);

        if (adesso.isBefore(asta.getScadenza())) {
            return false;
        }

        User vincitore = asta.getMigliorOfferente();

        // 3. Liquidazione in presenza di un vincitore
        if (vincitore != null) {

            User venditore = asta.getVenditore();
            BigDecimal importo = asta.getPrezzoCorrente();

            // Verifica della consistenza del credito
            if (vincitore.getCreditoBloccato().compareTo(importo) < 0 ||
                    vincitore.getCredito().compareTo(importo) < 0) {
                throw new IllegalStateException(
                        "Credito del vincitore inconsistente");
            }

            BigDecimal nuovoCreditoVenditore =
                    venditore.getCredito().add(importo);

            if (nuovoCreditoVenditore.compareTo(MAX_IMPORTO) > 0) {
                throw new IllegalStateException(
                        "Superato il credito massimo rappresentabile");
            }

            // Addebito al vincitore
            vincitore.setCredito(
                    vincitore.getCredito().subtract(importo));

            vincitore.setCreditoBloccato(
                    vincitore.getCreditoBloccato().subtract(importo));

            // Accredito al venditore
            venditore.setCredito(nuovoCreditoVenditore);

            // Registrazione dei movimenti
            registraMovimento(vincitore, asta,
                    MovementType.ADDEBITO, importo, adesso);

            registraMovimento(venditore, asta,
                    MovementType.ACCREDITO, importo, adesso);
        }
        // 4. Chiusura dell'asta
        asta.setStato(AuctionStatus.CHIUSA);
        asta.setDataChiusura(adesso);

        return true;
    }

    @Transactional
    public Auction annullaAstaVenditore(Long auctionId, Long venditoreId) {
        Auction asta = trovaAstaPerAnnullamento(auctionId, venditoreId);
        User venditore = asta.getVenditore();

        if (!venditore.getId().equals(venditoreId)) {
            throw new DatiNonValidiException("Solo il venditore può annullare la propria asta");
        }
        if (asta.getMigliorOfferente() != null || bidRepository.existsByAstaId(auctionId)) {
            throw new DatiNonValidiException("Il venditore non può annullare un'asta con offerte");
        }

        LocalDateTime adesso = verificaScadenzaAnnullamento(asta);
        registraAnnullamento(asta, venditore, null, adesso);
        return asta;
    }

    @Transactional
    public Auction annullaAstaAmministratore(Long auctionId, Long amministratoreId, String motivazione) {
        if (motivazione == null || motivazione.isBlank()) {
            throw new DatiNonValidiException("La motivazione è obbligatoria");
        }
        motivazione = motivazione.strip();
        if (motivazione.length() > 500) {
            throw new DatiNonValidiException("La motivazione non può superare 500 caratteri");
        }

        Auction asta = trovaAstaPerAnnullamento(auctionId, amministratoreId);
        User amministratore = userRepository.findById(amministratoreId).orElseThrow(
                () -> new RisorsaNonTrovataException("Utente non trovato: " + amministratoreId));

        LocalDateTime adesso = verificaScadenzaAnnullamento(asta);
        User migliorOfferente = asta.getMigliorOfferente();
        if (migliorOfferente != null) {
            BigDecimal importo = asta.getPrezzoCorrente();
            BigDecimal creditoBloccato = migliorOfferente.getCreditoBloccato();

            if (creditoBloccato.compareTo(importo) < 0) {
                throw new IllegalStateException("Credito bloccato del miglior offerente inconsistente");
            }

            migliorOfferente.setCreditoBloccato(creditoBloccato.subtract(importo));
            registraMovimento(migliorOfferente, asta, MovementType.SBLOCCO, importo, adesso);
        }

        registraAnnullamento(asta, amministratore, motivazione, adesso);
        return asta;
    }

    private Auction trovaAstaPerAnnullamento(Long auctionId, Long autoreId) {
        if (auctionId == null || autoreId == null) {
            throw new DatiNonValidiException("Identificativi obbligatori");
        }

        Auction asta = trovaAsta(auctionId);
        if (asta.getStato() != AuctionStatus.APERTA) {
            throw new AstaNonApertaException("L'asta non è aperta: " + auctionId);
        }
        return asta;
    }


    private LocalDateTime verificaScadenzaAnnullamento(Auction asta) {
        LocalDateTime adesso = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        if (!adesso.isBefore(asta.getScadenza())) {
            throw new AstaNonApertaException("L'asta è scaduta: " + asta.getId());
        }
        return adesso;
    }


    private void registraAnnullamento(
            Auction asta, User autore, String motivazione, LocalDateTime adesso) {
        asta.setStato(AuctionStatus.ANNULLATA);
        asta.setAnnullataDa(autore);
        asta.setDataAnnullamento(adesso);
        asta.setMotivazioneAnnullamento(motivazione);
    }

    private void registraMovimento(User utente, Auction asta, MovementType tipo, BigDecimal importo,
                                   LocalDateTime dataOra) {
        CreditMovement movimento = new CreditMovement();

        movimento.setUtente(utente);
        movimento.setAsta(asta);
        movimento.setTipo(tipo);
        movimento.setImporto(importo);
        movimento.setDataOra(dataOra);

        creditMovementRepository.save(movimento);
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


    private void applicaAntiSniping(Auction asta, LocalDateTime adesso) {

        LocalDateTime scadenza = asta.getScadenza();
        LocalDateTime inizioFinestra = scadenza.minusSeconds(FINESTRA_ANTI_SNIPING);

        if (adesso.isBefore(inizioFinestra)) {
            return;
        }
        LocalDateTime nuovaScadenza = scadenza.plusSeconds(ESTENSIONE_ANTI_SNIPING);

        if (nuovaScadenza.isAfter(asta.getScadenzaMassima())) {
            nuovaScadenza = asta.getScadenzaMassima();
        }
        asta.setScadenza(nuovaScadenza);
    }
}