package com.example.astaonline.scheduler;

import com.example.astaonline.entities.AuctionStatus;
import com.example.astaonline.repositories.AuctionRepository;
import com.example.astaonline.services.AuctionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class AuctionScheduler {

    private static final Logger log = LoggerFactory.getLogger(AuctionScheduler.class);

    private final AuctionRepository auctionRepository;
    private final AuctionService auctionService;

    public AuctionScheduler(AuctionRepository auctionRepository, AuctionService auctionService) {
        this.auctionRepository = auctionRepository;
        this.auctionService = auctionService;
    }

    @Scheduled(fixedDelayString = "${asta.scheduler.intervallo-secondi}", timeUnit = TimeUnit.SECONDS)
    public void chiudiAsteScadute() {
        LocalDateTime adesso = LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        List<Long> idScadute = auctionRepository.findIdAsteScadute(AuctionStatus.APERTA, adesso);

        for (Long astaId : idScadute) {
            try {
                auctionService.closeAuction(astaId);
            } catch (RuntimeException ex) {
                log.error("Chiusura automatica fallita per l'asta {}", astaId, ex);
            }
        }
    }
}
