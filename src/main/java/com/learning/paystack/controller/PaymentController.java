package com.learning.paystack.controller;

import com.learning.paystack.dto.ApiResponse;
import com.learning.paystack.dto.PaymentRequest;
import com.learning.paystack.dto.PaymentResponse;
import com.learning.paystack.dto.paystack.PaystackWebhookPayload;
import com.learning.paystack.service.PaymentService;
import com.learning.paystack.service.WebhookSecurityService;
import com.learning.paystack.service.WebhookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final WebhookService webhookService;
    private final WebhookSecurityService webhookSecurityService;

    @PostMapping("/initiate")
    public ResponseEntity<ApiResponse<PaymentResponse>> initiatePayment(
            @Valid @RequestBody PaymentRequest request) {
        log.info("Initiating payment for email: {}", request.getEmail());
        PaymentResponse response = paymentService.initiatePayment(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(response, "Payment initiated successfully"));
    }

    @GetMapping("/verify/{reference}")
    public ResponseEntity<ApiResponse<PaymentResponse>> verifyPayment(
            @PathVariable String reference) {
        log.info("Verifying payment: {}", reference);
        PaymentResponse response = paymentService.verifyPayment(reference);
        return ResponseEntity.ok(ApiResponse.success(response, "Payment verified successfully"));
    }

    @GetMapping("/{reference}")
    public ResponseEntity<ApiResponse<PaymentResponse>> getPayment(
            @PathVariable String reference) {
        log.info("Fetching payment: {}", reference);
        PaymentResponse response = paymentService.getPaymentByReference(reference);
        return ResponseEntity.ok(ApiResponse.success(response, "Payment retrieved successfully"));
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getPaymentsByEmail(
            @PathVariable String email) {
        log.info("Fetching payments for email: {}", email);
        List<PaymentResponse> responses = paymentService.getPaymentsByEmail(email);
        return ResponseEntity.ok(ApiResponse.success(responses, "Payments retrieved successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getAllPayments() {
        log.info("Fetching all payments");
        List<PaymentResponse> responses = paymentService.getAllPayments();
        return ResponseEntity.ok(ApiResponse.success(responses, "All payments retrieved successfully"));
    }

    @PostMapping("/webhook")
    public ResponseEntity<Map<String, String>> handleWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(value = "x-paystack-signature", required = false) String signature) {

        log.info("Received webhook event");

        if (signature == null || signature.isEmpty()) {
            log.warn("Webhook request missing signature header");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("status", "error", "message", "Missing signature"));
        }

        if (!webhookSecurityService.verifySignature(rawPayload, signature)) {
            log.warn("Webhook signature verification failed");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("status", "error", "message", "Invalid signature"));
        }

        try {
            PaystackWebhookPayload payload = parseWebhookPayload(rawPayload);
            webhookService.processWebhook(payload);
            return ResponseEntity.ok(Map.of("status", "success"));
        } catch (Exception e) {
            log.error("Error processing webhook", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("status", "error", "message", "Processing failed"));
        }
    }

    @GetMapping("/callback")
    public ResponseEntity<ApiResponse<PaymentResponse>> handleCallback(
            @RequestParam String reference) {
        log.info("Handling callback for reference: {}", reference);
        PaymentResponse response = paymentService.verifyPayment(reference);
        return ResponseEntity.ok(ApiResponse.success(response, "Payment callback processed successfully"));
    }

    private PaystackWebhookPayload parseWebhookPayload(String rawPayload) {
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.readValue(rawPayload, PaystackWebhookPayload.class);
        } catch (Exception e) {
            log.error("Error parsing webhook payload", e);
            throw new RuntimeException("Failed to parse webhook payload", e);
        }
    }
}