package com.loanapp.notification;

/**
 * The event can never be handled, however often we retry (for example it has no eventId).
 * KafkaConsumerConfig marks it "not retryable", so it goes straight to the dead-letter topic.
 */
public class InvalidEventException extends RuntimeException {

    public InvalidEventException(String message) {
        super(message);
    }
}
