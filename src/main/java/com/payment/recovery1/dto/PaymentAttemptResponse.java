package com.payment.recovery1.dto;

import com.payment.recovery1.enums.PaymentOutcome;
import com.payment.recovery1.enums.PaymentStatus;
import java.time.LocalDateTime;

public record PaymentAttemptResponse(

        Long id,
        Long paymentId,
        int attemptNumber,
        PaymentOutcome outcome,
        PaymentStatus status,
        String failureReason,
        LocalDateTime attemptedAt

) {
}
