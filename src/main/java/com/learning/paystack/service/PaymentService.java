package com.learning.paystack.service;

import com.learning.paystack.config.PaystackConfig;
import com.learning.paystack.dto.PaymentRequest;
import com.learning.paystack.dto.PaymentResponse;
import com.learning.paystack.dto.paystack.PaystackInitRequest;
import com.learning.paystack.dto.paystack.PaystackInitResponse;
import com.learning.paystack.dto.paystack.PaystackVerifyResponse;
import com.learning.paystack.entity.Payment;
import com.learning.paystack.entity.PaymentStatus;
import com.learning.paystack.exception.PaymentException;
import com.learning.paystack.exception.ResourceNotFoundException;
import com.learning.paystack.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaystackService paystackService;
    private final PaystackConfig paystackConfig;

    public PaymentResponse initiatePayment(PaymentRequest  paymentRequest) {
        String reference = generateReference();

        BigDecimal amountInKobo = convertToKobo(paymentRequest.getAmount());

        PaystackInitRequest paystackRequest = PaystackInitRequest.builder()
                .email(paymentRequest.getEmail())
                .amount(amountInKobo.toString())
                .currency(paymentRequest.getCurrency())
                .reference(reference)
                .callbackUrl(paystackConfig.getCallbackUrl())
                .metadata(paymentRequest.getMetadata())
                .build();

        PaystackInitResponse paystackResponse = paystackService.initializeTransaction(paystackRequest);

        Payment payment = Payment.builder()
                .reference(reference)
                .email(paymentRequest.getEmail())
                .amount(paymentRequest.getAmount())
                .currency(paymentRequest.getCurrency())
                .status(PaymentStatus.PENDING)
                .accessCode(paystackResponse.getData().getAccessCode())
                .authorizationUrl(paystackResponse.getData().getAuthorizationUrl())
                .metadata(paymentRequest.getMetadata())
                .build();

        Payment savedPayment = paymentRepository.save(payment);
        log.info("Payment initiated with id {}", savedPayment.getId());

        return mapToResponse(savedPayment);
    }

    public PaymentResponse verifyPayment(String reference) {
        Payment payment = paymentRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));

        if (payment.getStatus() == PaymentStatus.SUCCESS) {
            log.info("Payment successfully verified");
            return mapToResponse(payment);
        }

        PaystackVerifyResponse verifyResponse = paystackService.verifyTransaction(reference);
        PaystackVerifyResponse.PaystackVerifyData data = verifyResponse.getData();

        if ("success".equalsIgnoreCase(data.getStatus())) {
            BigDecimal amountFromPaystack = convertFromKobo(data.getAmount());

            if (!payment.getAmount().equals(amountFromPaystack)) {
                log.error("Amount mismatch for payment {}: expected {}, got {}", reference, payment.getAmount(), amountFromPaystack);
                throw new PaymentException("Payment amount verification failed");
            }

            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setPaystackReference(data.getReference());
            payment.setChannel(data.getChannel());
            payment.setPaidAt(data.getPaidAt());

            log.info("Payment successfully verified");
        } else {
            payment.setStatus(PaymentStatus.FAILED);
            log.warn("Payment failed");
        }

        Payment updatedPayment = paymentRepository.save(payment);
        return mapToResponse(updatedPayment);
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentByReference(String reference) {
        Payment payment = paymentRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found for reference: " + reference));

        return mapToResponse(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByEmail(String email) {
        return paymentRepository.findByEmail(email)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getAllPayments() {
        return paymentRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private String generateReference() {
        String reference;
        do {
            reference = "PAY_" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        } while (paymentRepository.existsByReference(reference));
        return reference;
    }

    private BigDecimal convertToKobo(BigDecimal amount) {
        return amount.multiply(BigDecimal.valueOf(100));
    }

    private BigDecimal convertFromKobo(BigDecimal amount) {
        return amount.divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    private PaymentResponse mapToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .reference(payment.getReference())
                .email(payment.getEmail())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .status(payment.getStatus())
                .authorizationUrl(payment.getAuthorizationUrl())
                .accessCode(payment.getAccessCode())
                .createdAt(payment.getCreatedAt())
                .build();
    }
}
