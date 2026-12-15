package com.payment.recovery1.repository;

import com.payment.recovery1.model.PaymentAttempt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttempt, Long> {
    List<PaymentAttempt> findByPayment_IdOrderByAttemptNumberAsc(Long paymentId);
}
