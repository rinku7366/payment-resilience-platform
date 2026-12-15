package com.payment.recovery1.service;

import com.payment.recovery1.dto.PaymentAttemptResponse;
import com.payment.recovery1.dto.PaymentRequest;
import com.payment.recovery1.enums.PaymentOutcome;
import com.payment.recovery1.enums.PaymentStatus;
import com.payment.recovery1.exception.InvalidPaymentStateException;
import com.payment.recovery1.exception.PaymentNotFoundException;
import com.payment.recovery1.exception.RetryLimitExceededException;
import com.payment.recovery1.model.Payment;
import com.payment.recovery1.model.PaymentAttempt;
import com.payment.recovery1.repository.PaymentAttemptRepository;
import com.payment.recovery1.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {
    private static final int MAX_RETRY_COUNT = 3;

    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            PaymentAttemptRepository paymentAttemptRepository) {
        this.paymentRepository = paymentRepository;
        this.paymentAttemptRepository = paymentAttemptRepository;
    }

    public Payment createPayment(PaymentRequest request) {

        Payment payment = new Payment();

        payment.setTransactionId(
                UUID.randomUUID().toString());

        payment.setAmount(request.getAmount());

        payment.setStatus(PaymentStatus.PENDING);

        payment.setRetryCount(0);

        payment.setCreatedAt(LocalDateTime.now());

        return paymentRepository.save(payment);
    }

    public List<Payment> getAllPayments() {

        return paymentRepository.findAll();
    }

    public List<Payment> getPaymentsByStatus(PaymentStatus status) {
        return paymentRepository.findByStatus(status);
    }

    public Payment getPaymentById(Long id) {

        return paymentRepository.findById(id)
                .orElseThrow(() ->
                        new PaymentNotFoundException(
                                "Payment not found with ID: " + id
                        ));
    }
    @Transactional
    public Payment processPayment(
            Long id, PaymentOutcome outcome) {

        Payment payment = getPaymentById(id);

        if (payment.getStatus() != PaymentStatus.PENDING
                || payment.getFailureReason() != null) {

            throw new InvalidPaymentStateException(
                    "Payment is not eligible for processing"
            );
        }

        applyPaymentOutcome(payment, outcome);

        recordPaymentAttempt(payment, outcome);

        return paymentRepository.save(payment);
    }


    private void applyPaymentOutcome(
            Payment payment, PaymentOutcome outcome) {

        switch (outcome) {

            case SUCCESS:
                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setFailureReason(null);
                break;

            case INSUFFICIENT_FUNDS:
                payment.setStatus(PaymentStatus.FAILURE);
                payment.setFailureReason("INSUFFICIENT_FUNDS");
                break;

            case BANK_SERVER_DOWN:
                payment.setStatus(PaymentStatus.FAILURE);
                payment.setFailureReason("BANK_SERVER_DOWN");
                break;

            case NETWORK_TIMEOUT:
                payment.setStatus(PaymentStatus.PENDING);
                payment.setFailureReason("NETWORK_TIMEOUT");
                break;
        }
    }
    @Transactional
    public Payment retryPayment(
            Long id, PaymentOutcome outcome) {

        Payment payment = getPaymentById(id);

        if (payment.getStatus() != PaymentStatus.FAILURE) {

            throw new InvalidPaymentStateException(
                    "Only failed payments can be retried"
            );
        }

        if (!"BANK_SERVER_DOWN".equals(
                payment.getFailureReason())) {

            throw new InvalidPaymentStateException(
                    "Payment failure is not eligible for retry"
            );
        }

        if (payment.getRetryCount() >= MAX_RETRY_COUNT) {

            throw new RetryLimitExceededException(
                    "Maximum retry limit reached"
            );
        }

        payment.setRetryCount(
                payment.getRetryCount() + 1
        );

        applyPaymentOutcome(payment, outcome);

        recordPaymentAttempt(payment, outcome);

        return paymentRepository.save(payment);
    }
    public List<Payment> getRetryEligiblePayments() {

        return paymentRepository
                .findByStatusAndFailureReasonAndRetryCountLessThan(
                        PaymentStatus.FAILURE,
                        "BANK_SERVER_DOWN",
                        MAX_RETRY_COUNT
                );
    }

    private void recordPaymentAttempt(
            Payment payment,
            PaymentOutcome outcome) {

        PaymentAttempt attempt = new PaymentAttempt();

        attempt.setPayment(payment);

        attempt.setAttemptNumber(
                payment.getRetryCount() + 1
        );

        attempt.setOutcome(outcome);

        attempt.setStatus(payment.getStatus());

        attempt.setFailureReason(
                payment.getFailureReason()
        );

        attempt.setAttemptedAt(LocalDateTime.now());

        paymentAttemptRepository.save(attempt);
    }
    @Transactional(readOnly = true)
    public List<PaymentAttemptResponse> getPaymentAttempts(Long id) {

        getPaymentById(id);

        List<PaymentAttempt> attempts =
                paymentAttemptRepository
                        .findByPayment_IdOrderByAttemptNumberAsc(id);

        List<PaymentAttemptResponse> response =
                new ArrayList<>();

        for (PaymentAttempt attempt : attempts) {

            PaymentAttemptResponse dto =
                    new PaymentAttemptResponse(
                            attempt.getId(),
                            id,
                            attempt.getAttemptNumber(),
                            attempt.getOutcome(),
                            attempt.getStatus(),
                            attempt.getFailureReason(),
                            attempt.getAttemptedAt()
                    );

            response.add(dto);
        }

        return response;
    }
}
