package com.payment.recovery1.scheduler;

import com.payment.recovery1.model.Payment;
import com.payment.recovery1.service.PaymentService;
import com.payment.recovery1.gateway.MockPaymentGateway;
import com.payment.recovery1.enums.PaymentOutcome;

import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Component
public class PaymentRetryScheduler {

    private final PaymentService paymentService;

    private final MockPaymentGateway paymentGateway;

    private static final Logger logger =
            LoggerFactory.getLogger(
                    PaymentRetryScheduler.class
            );

    public PaymentRetryScheduler(
            PaymentService paymentService,
            MockPaymentGateway paymentGateway) {

        this.paymentService = paymentService;
        this.paymentGateway = paymentGateway;
    }

    @Scheduled(fixedDelay = 30000)
    public void retryFailedPayments() {

        List<Payment> payments =
                paymentService.getRetryEligiblePayments();

        for (Payment payment : payments) {

            try {

                PaymentOutcome outcome =
                        paymentGateway.retryPayment();

                Payment updatedPayment =
                        paymentService.retryPayment(
                                payment.getId(),
                                outcome
                        );

                logger.info(
                        "Payment {} retried. Status: {}",
                        updatedPayment.getId(),
                        updatedPayment.getStatus()
                );

            } catch (Exception ex) {

                logger.error(
                        "Retry failed for payment {}",
                        payment.getId(),
                        ex
                );
            }
        }
    }
}