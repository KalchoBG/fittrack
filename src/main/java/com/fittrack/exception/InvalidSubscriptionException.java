package com.fittrack.exception;

/**
 * Хвърля се при невалидни данни за абонамент
 * (празно име, неположителна цена, отрицателни посещения,
 *  опит за посещение при неактивен/изчерпан абонамент, невалидна отстъпка).
 */
public class InvalidSubscriptionException extends RuntimeException {

    public InvalidSubscriptionException(String message) {
        super(message);
    }

    public InvalidSubscriptionException(String message, Throwable cause) {
        super(message, cause);
    }
}
