package com.payment.recovery1.exception;

public class RetryLimitExceededException extends RuntimeException {
    public RetryLimitExceededException(String message) {
        super(message);
    }
}
