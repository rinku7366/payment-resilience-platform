package com.payment.recovery1.repository;

import com.payment.recovery1.enums.PaymentStatus;
import com.payment.recovery1.model.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByStatus(PaymentStatus status);

    List<Payment> findByStatusAndFailureReasonAndRetryCountLessThan(
            PaymentStatus status, String failureReason, int retryCount);
}
