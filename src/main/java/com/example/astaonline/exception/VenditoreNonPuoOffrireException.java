package com.example.astaonline.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.FORBIDDEN)
public class VenditoreNonPuoOffrireException extends RuntimeException {

    public VenditoreNonPuoOffrireException(String message) {
        super(message);
    }
}