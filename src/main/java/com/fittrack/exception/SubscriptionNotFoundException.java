package com.fittrack.exception;

/**
 * Хвърля се при опит за работа с абонамент, който не съществува в базата данни.
 */
public class SubscriptionNotFoundException extends RuntimeException {

    public SubscriptionNotFoundException(String message) {
        super(message);
    }

    public SubscriptionNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
