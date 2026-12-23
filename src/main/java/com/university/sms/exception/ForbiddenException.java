package com.university.sms.exception;

/** The user's role allows this action, but not on this record -> HTTP 403 with a clear message. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
