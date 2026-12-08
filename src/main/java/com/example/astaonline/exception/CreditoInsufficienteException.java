package com.example.astaonline.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class CreditoInsufficienteException extends RuntimeException {

    public CreditoInsufficienteException(String message) {
        super(message);
    }
}