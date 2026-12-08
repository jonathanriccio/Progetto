package com.example.astaonline.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class AstaNonApertaException extends RuntimeException {

    public AstaNonApertaException(String message) {
        super(message);
    }
}