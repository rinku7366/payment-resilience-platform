package com.payment.recovery1.gateway;

import com.payment.recovery1.enums.PaymentOutcome;
import org.springframework.stereotype.Component;

import java.util.Random;

@Component
public class MockPaymentGateway {

    private final Random random = new Random();

    public PaymentOutcome retryPayment() {

        int result = random.nextInt(100);

        if (result < 70) {

            return PaymentOutcome.SUCCESS;

        } else if (result < 90) {

            return PaymentOutcome.BANK_SERVER_DOWN;

        } else {

            return PaymentOutcome.NETWORK_TIMEOUT;
        }
    }
}