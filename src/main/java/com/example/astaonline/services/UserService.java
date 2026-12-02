
package com.example.astaonline.services;

import com.example.astaonline.entities.User;
import com.example.astaonline.exception.DatiNonValidiException;
import com.example.astaonline.exception.RisorsaNonTrovataException;
import com.example.astaonline.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User creaUtente(User nuovo) {
        if (nuovo == null) {
            throw new DatiNonValidiException("I dati dell'utente sono obbligatori");
        }

        if (nuovo.getUsername() == null || nuovo.getUsername().isBlank()) {
            throw new DatiNonValidiException("Lo username è obbligatorio");
        }

        if (nuovo.getEmail() == null || nuovo.getEmail().isBlank()) {
            throw new DatiNonValidiException("L'email è obbligatoria");
        }

        if (nuovo.getUsername().length() > 50) {
            throw new DatiNonValidiException("Lo username non può superare 50 caratteri");
        }

        if (nuovo.getEmail().length() > 255) {
            throw new DatiNonValidiException("L'email non può superare 255 caratteri");
        }

        if (userRepository.findByUsername(nuovo.getUsername()).isPresent()) {
            throw new DatiNonValidiException("Username già in uso: " + nuovo.getUsername());
        }

        if (userRepository.existsByEmail(nuovo.getEmail())) {
            throw new DatiNonValidiException("Email già in uso");
        }

        User utente = new User();
        utente.setUsername(nuovo.getUsername());
        utente.setEmail(nuovo.getEmail());
        utente.setCredito(BigDecimal.ZERO);
        utente.setCreditoBloccato(BigDecimal.ZERO);

        return userRepository.save(utente);
    }

    @Transactional(readOnly = true)
    public User trovaUtente(Long id) {
        return userRepository.findById(id).orElseThrow(
                () -> new RisorsaNonTrovataException("Utente non trovato: " + id));
    }
}
