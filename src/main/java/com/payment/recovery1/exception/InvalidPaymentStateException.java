package com.payment.recovery1.exception;

public class InvalidPaymentStateException
     extends RuntimeException {

    public InvalidPaymentStateException(String message) {
            super(message);
        }
}
