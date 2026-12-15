package com.payment.recovery1.dto;

import com.payment.recovery1.enums.PaymentOutcome;
import jakarta.validation.constraints.NotNull;

public class PaymentProcessRequest {
    @NotNull(message = "Outcome is required")
    private PaymentOutcome outcome;

    public PaymentOutcome getOutcome() {
        return outcome;
    }

    public void setOutcome(PaymentOutcome outcome) {
        this.outcome = outcome;
    }
}
