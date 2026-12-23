package com.university.sms.exception;

/** Thrown for duplicates and timetable clashes. Becomes HTTP 409. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
