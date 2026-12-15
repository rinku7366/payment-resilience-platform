package com.payment.recovery1.service;

import com.payment.recovery1.model.Payment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentExplanationService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentExplanationService.class);

    private final PaymentService payments;
    private final ObjectProvider<ChatModel> chatModels;

    public PaymentExplanationService(PaymentService payments, ObjectProvider<ChatModel> chatModels) {
        this.payments = payments;
        this.chatModels = chatModels;
    }

    public String explain(Long paymentId) {
        Payment payment = payments.getPaymentById(paymentId);
        ChatModel chatModel = chatModels.getIfAvailable();
        if (chatModel == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AI explanations are disabled");
        }

        String failureReason = switch (payment.getFailureReason()) {
            case "BANK_SERVER_DOWN" -> "bank server unavailable";
            case "INSUFFICIENT_FUNDS" -> "insufficient funds";
            case "NETWORK_TIMEOUT" -> "network timeout";
            case null -> "none";
            default -> "unknown";
        };
        String explanation;
        try {
            explanation = ChatClient.create(chatModel).prompt()
                    .system("""
                            Explain the payment status in two short sentences for a support operator.
                            Use only the supplied facts. A pending payment may still have an unknown final outcome.
                            Do not claim that a retry has been scheduled or say whether a retry is authorized.
                            """)
                    .user("Status: %s. Failure reason: %s. Retries completed: %d."
                            .formatted(payment.getStatus(), failureReason, payment.getRetryCount()))
                    .call()
                    .content();
        } catch (RuntimeException ex) {
            logger.warn("Payment explanation provider failed ({})", ex.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI explanation provider is unavailable");
        }
        if (!StringUtils.hasText(explanation)) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI explanation provider returned no text");
        }
        return explanation;
    }
}
