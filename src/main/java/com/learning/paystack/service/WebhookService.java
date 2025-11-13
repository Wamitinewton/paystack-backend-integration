package com.learning.paystack.service;

import com.learning.paystack.dto.PaymentNotification;
import com.learning.paystack.dto.paystack.PaystackWebhookPayload;
import com.learning.paystack.entity.Payment;
import com.learning.paystack.entity.PaymentStatus;
import com.learning.paystack.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebhookService {

    private final PaymentRepository paymentRepository;
    private final WebSocketNotificationService notificationService;

    @Transactional
    public void processWebhook(PaystackWebhookPayload payload) {
        String event = payload.getEvent();
        log.info("Processing webhook event: {}", event);

        switch (event) {
            case "charge.success" -> handleChargeSuccess(payload.getData(), event);
            case "charge.failed" -> handleChargeFailed(payload.getData(), event);
            default -> log.info("Unhandled webhook event: {}", event);
        }
    }

    private void handleChargeSuccess(Map<String, Object> data, String event) {
        String reference = (String) data.get("reference");

        paymentRepository.findByReference(reference).ifPresentOrElse(
                payment -> {
                    if (payment.getStatus() != PaymentStatus.SUCCESS) {
                        updatePaymentFromWebhook(payment, data, PaymentStatus.SUCCESS);
                        sendNotification(payment, event);
                        log.info("Payment marked as SUCCESS via webhook: {}", reference);
                    }
                },
                () -> log.warn("Payment not found for webhook reference: {}", reference)
        );
    }

    private void handleChargeFailed(Map<String, Object> data, String event) {
        String reference = (String) data.get("reference");

        paymentRepository.findByReference(reference).ifPresentOrElse(
                payment -> {
                    if (payment.getStatus() == PaymentStatus.PENDING) {
                        payment.setStatus(PaymentStatus.FAILED);
                        paymentRepository.save(payment);
                        sendNotification(payment, event);
                        log.info("Payment marked as FAILED via webhook: {}", reference);
                    }
                },
                () -> log.warn("Payment not found for webhook reference: {}", reference)
        );
    }

    private void updatePaymentFromWebhook(Payment payment, Map<String, Object> data, PaymentStatus status) {
        payment.setStatus(status);
        payment.setPaystackReference((String) data.get("reference"));
        payment.setChannel((String) data.get("channel"));

        Object paidAtObj = data.get("paid_at");
        if (paidAtObj != null) {
            payment.setPaidAt(LocalDateTime.parse(paidAtObj.toString()));
        }

        Object amountObj = data.get("amount");
        if (amountObj != null) {
            BigDecimal webhookAmount = new BigDecimal(amountObj.toString())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

            if (!payment.getAmount().equals(webhookAmount)) {
                log.error("Amount mismatch in webhook for {}: expected {}, got {}",
                        payment.getReference(), payment.getAmount(), webhookAmount);
            }
        }

        paymentRepository.save(payment);
    }

    private void sendNotification(Payment payment, String event) {
        PaymentNotification notification = PaymentNotification.builder()
                .reference(payment.getReference())
                .email(payment.getEmail())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .channel(payment.getChannel())
                .event(event)
                .timestamp(LocalDateTime.now())
                .build();

        notificationService.sendPaymentUpdate(notification);
        notificationService.sendGlobalPaymentUpdate(notification);
    }
}