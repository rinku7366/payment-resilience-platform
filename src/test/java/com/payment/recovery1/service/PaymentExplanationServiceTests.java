package com.payment.recovery1.service;

import com.payment.recovery1.enums.PaymentStatus;
import com.payment.recovery1.model.Payment;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PaymentExplanationServiceTests {

    @Test
    void usesOnlyPaymentStatusRecognizedFailureReasonAndRetryCount() {
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.FAILURE);
        payment.setFailureReason("BANK_SERVER_DOWN");
        payment.setRetryCount(1);
        payment.setAmount(new BigDecimal("51.24"));
        payment.setTransactionId("private-transaction-id");

        PaymentService payments = mock(PaymentService.class);
        when(payments.getPaymentById(483L)).thenReturn(payment);
        ChatModel model = prompt -> {
            assertThat(prompt.getUserMessage().getText())
                    .isEqualTo("Status: FAILURE. Failure reason: bank server unavailable. Retries completed: 1.");
            return new ChatResponse(List.of(
                    new Generation(new AssistantMessage("The bank server was unavailable."))));
        };
        var beans = new DefaultListableBeanFactory();
        beans.registerSingleton("chatModel", model);
        var explanations = new PaymentExplanationService(payments, beans.getBeanProvider(ChatModel.class));

        assertThat(explanations.explain(483L)).isEqualTo("The bank server was unavailable.");
    }
}
