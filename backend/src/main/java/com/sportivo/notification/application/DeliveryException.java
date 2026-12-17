package com.sportivo.notification.application;

/**
 * A channel could not deliver a message (W3, Section 5.3.5). It is the only exception
 * that NotificationService catches: programming errors are not hidden.
 */
public class DeliveryException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
