package com.learning.paystack.service;

import com.learning.paystack.dto.PaymentNotification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class WebSocketNotificationService {

    private final SimpMessagingTemplate simpMessagingTemplate;

    public void sendPaymentUpdate(PaymentNotification notification) {
        String destination = "/topic/payments" + notification.getReference();
        log.info("Sending message to {}", destination);
        simpMessagingTemplate.convertAndSend(destination, notification);
    }

    public void sendGlobalPaymentUpdate(PaymentNotification notification) {
        String destination = "/topic/payments";
        log.info("Sending global message to {}", destination);
        simpMessagingTemplate.convertAndSend(destination, notification);
    }
}
