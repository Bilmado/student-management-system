package com.university.sms.exception;

/** Thrown when the request breaks a business rule. Becomes HTTP 400. */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
