package com.payment.recovery1.controller;

import com.payment.recovery1.dto.PaymentAttemptResponse;
import com.payment.recovery1.dto.PaymentProcessRequest;
import com.payment.recovery1.dto.PaymentRequest;
import com.payment.recovery1.enums.PaymentStatus;
import com.payment.recovery1.model.Payment;
import com.payment.recovery1.service.PaymentService;
import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(
            PaymentService paymentService) {

        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Payment createPayment(
            @Valid @RequestBody PaymentRequest request) {

        return paymentService.createPayment(request);
    }

    @GetMapping
    public List<Payment> getAllPayments() {

        return paymentService.getAllPayments();
    }

    @GetMapping("/{id}")
    public Payment getPaymentById(
            @PathVariable Long id) {

        return paymentService.getPaymentById(id);
    }
    @PatchMapping("/{id}/process")
    public Payment processPayment(
            @PathVariable Long id,
            @Valid @RequestBody PaymentProcessRequest request) {

        return paymentService.processPayment(
                id, request.getOutcome()
        );
    }
    @GetMapping("/status/{status}")
    public List<Payment> getPaymentsByStatus(
            @PathVariable PaymentStatus status) {

        return paymentService.getPaymentsByStatus(status);
    }
    @PatchMapping("/{id}/retry")
    public Payment retryPayment(
            @PathVariable Long id,
            @Valid @RequestBody PaymentProcessRequest request) {

        return paymentService.retryPayment(
                id, request.getOutcome()
        );
    }
    @GetMapping("/{id}/attempts")
    public List<PaymentAttemptResponse> getPaymentAttempts(
            @PathVariable Long id) {

        return paymentService.getPaymentAttempts(id);
    }
}
