package com.example.mamahelper.controller.exceptions;

// Breaks a business rule → 400
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
