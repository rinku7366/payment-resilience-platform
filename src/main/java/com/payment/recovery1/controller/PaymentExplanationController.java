package com.payment.recovery1.controller;

import com.payment.recovery1.service.PaymentExplanationService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class PaymentExplanationController {

    private final PaymentExplanationService explanations;

    public PaymentExplanationController(PaymentExplanationService explanations) {
        this.explanations = explanations;
    }

    @PostMapping("/api/payments/{id}/recovery-explanation")
    public Map<String, String> explain(@PathVariable Long id) {
        return Map.of("explanation", explanations.explain(id));
    }
}
