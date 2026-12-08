package com.example.astaonline.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class OffertaTroppoBassaException extends RuntimeException {

    public OffertaTroppoBassaException(String message) {
        super(message);
    }
}