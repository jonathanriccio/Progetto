
package com.example.astaonline.services;

import com.example.astaonline.entities.CreditMovement;
import com.example.astaonline.entities.MovementType;
import com.example.astaonline.entities.RechargeRequest;
import com.example.astaonline.entities.RechargeStatus;
import com.example.astaonline.entities.User;
import com.example.astaonline.exception.DatiNonValidiException;
import com.example.astaonline.exception.RisorsaNonTrovataException;
import com.example.astaonline.repositories.CreditMovementRepository;
import com.example.astaonline.repositories.RechargeRequestRepository;
import com.example.astaonline.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class RechargeRequestService {

    private final RechargeRequestRepository rechargeRequestRepository;
    private final UserRepository userRepository;
    private final CreditMovementRepository creditMovementRepository;

    private final BigDecimal massimoRicarica;

    private static final BigDecimal MAX_CREDITO =
            new BigDecimal("9999999999.99");

    public RechargeRequestService(
            RechargeRequestRepository rechargeRequestRepository,
            UserRepository userRepository,
            CreditMovementRepository creditMovementRepository,
            @Value("${asta.ricarica.massimo}") BigDecimal massimoRicarica) {

        this.rechargeRequestRepository = rechargeRequestRepository;
        this.userRepository = userRepository;
        this.creditMovementRepository = creditMovementRepository;

        if (massimoRicarica.signum() <= 0 ||
                massimoRicarica.compareTo(MAX_CREDITO) > 0 ||
                massimoRicarica.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Limite di ricarica non valido");
        }

        this.massimoRicarica = massimoRicarica;
    }

    @Transactional
    public RechargeRequest creaRichiesta(Long utenteId, BigDecimal importo) {

        if (importo == null || importo.signum() <= 0) {
            throw new DatiNonValidiException("L'importo deve essere positivo");
        }

        if (importo.compareTo(massimoRicarica) > 0) {
            throw new DatiNonValidiException("Superato il limite massimo di ricarica");
        }

        if (importo.stripTrailingZeros().scale() > 2) {
            throw new DatiNonValidiException("L'importo può avere al massimo due cifre decimali");
        }

        User utente = trovaUtente(utenteId);

        RechargeRequest richiesta = new RechargeRequest();
        richiesta.setUtente(utente);
        richiesta.setImporto(importo.setScale(2));
        richiesta.setStato(RechargeStatus.IN_ATTESA);
        richiesta.setDataRichiesta(LocalDateTime.now(ZoneOffset.UTC));

        return rechargeRequestRepository.save(richiesta);
    }

    @Transactional
    public RechargeRequest approvaRichiesta(Long richiestaId, Long amministratoreId) {

        RechargeRequest richiesta = trovaRichiesta(richiestaId);
        User amministratore = trovaUtente(amministratoreId);

        verificaDecisione(richiesta, amministratore);

        User utente = richiesta.getUtente();

        BigDecimal nuovoCredito = utente.getCredito().add(richiesta.getImporto());

        if (nuovoCredito.compareTo(MAX_CREDITO) > 0) {
            throw new DatiNonValidiException("Superato il credito massimo rappresentabile");
        }

        LocalDateTime adesso = LocalDateTime.now(ZoneOffset.UTC);

        utente.setCredito(nuovoCredito);

        richiesta.setStato(RechargeStatus.APPROVATA);
        richiesta.setAmministratore(amministratore);
        richiesta.setDataDecisione(adesso);

        CreditMovement movimento = new CreditMovement();
        movimento.setTipo(MovementType.RICARICA);
        movimento.setImporto(richiesta.getImporto());
        movimento.setUtente(utente);
        movimento.setRichiestaRicarica(richiesta);
        movimento.setDataOra(adesso);

        creditMovementRepository.save(movimento);

        return richiesta;
    }

    @Transactional
    public RechargeRequest rifiutaRichiesta(
            Long richiestaId,
            Long amministratoreId,
            String motivazione) {

        if (motivazione == null || motivazione.isBlank()) {
            throw new DatiNonValidiException("La motivazione è obbligatoria");
        }

        motivazione = motivazione.strip();

        if (motivazione.length() > 500) {
            throw new DatiNonValidiException("La motivazione non può superare 500 caratteri");
        }

        RechargeRequest richiesta = trovaRichiesta(richiestaId);
        User amministratore = trovaUtente(amministratoreId);

        verificaDecisione(richiesta, amministratore);

        richiesta.setStato(RechargeStatus.RIFIUTATA);
        richiesta.setAmministratore(amministratore);
        richiesta.setDataDecisione(LocalDateTime.now(ZoneOffset.UTC));
        richiesta.setMotivazioneRifiuto(motivazione);

        return richiesta;
    }

    @Transactional(readOnly = true)
    public Page<RechargeRequest> trovaRichiesteUtente(
            Long utenteId, int pageNumber, int pageSize) {

        trovaUtente(utenteId);

        Pageable pageable = creaPageable(pageNumber, pageSize);

        return rechargeRequestRepository
                .findByUtenteIdOrderByDataRichiestaDescIdDesc(utenteId, pageable);
    }

    @Transactional(readOnly = true)
    public Page<RechargeRequest> trovaRichiesteInAttesa(
            int pageNumber, int pageSize) {

        Pageable pageable = creaPageable(pageNumber, pageSize);

        return rechargeRequestRepository
                .findByStatoOrderByDataRichiestaAscIdAsc(
                        RechargeStatus.IN_ATTESA, pageable);
    }

    @Transactional(readOnly = true)
    public Page<RechargeRequest> trovaRichiesteValutate(
            int pageNumber, int pageSize) {

        Pageable pageable = creaPageable(pageNumber, pageSize);

        List<RechargeStatus> stati = List.of(
                RechargeStatus.APPROVATA,
                RechargeStatus.RIFIUTATA);

        return rechargeRequestRepository
                .findByStatoInOrderByDataDecisioneDescIdDesc(stati, pageable);
    }


    private User trovaUtente(Long id) {
        if (id == null) {
            throw new DatiNonValidiException("L'identificativo dell'utente è obbligatorio");
        }

        return userRepository.findById(id).orElseThrow(
                () -> new RisorsaNonTrovataException("Utente non trovato: " + id));
    }

    private RechargeRequest trovaRichiesta(Long id) {
        if (id == null) {
            throw new DatiNonValidiException("L'identificativo della richiesta è obbligatorio");
        }

        return rechargeRequestRepository.findById(id).orElseThrow(
                () -> new RisorsaNonTrovataException("Richiesta non trovata: " + id));
    }

    private void verificaDecisione(RechargeRequest richiesta, User amministratore) {
        if (richiesta.getStato() != RechargeStatus.IN_ATTESA) {
            throw new DatiNonValidiException("La richiesta è già stata valutata");
        }

        if (richiesta.getUtente().getId().equals(amministratore.getId())) {
            throw new DatiNonValidiException("Non puoi valutare una tua richiesta");
        }
    }

    private Pageable creaPageable(int pageNumber, int pageSize) {
        if (pageNumber < 0) {
            throw new DatiNonValidiException("Il numero di pagina non può essere negativo");
        }
        if (pageSize <= 0 || pageSize > 100) {
            throw new DatiNonValidiException("La dimensione della pagina deve essere compresa tra 1 e 100");
        }
        return PageRequest.of(pageNumber, pageSize);
    }

}