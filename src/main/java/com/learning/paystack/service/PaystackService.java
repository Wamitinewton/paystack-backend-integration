package com.learning.paystack.service;

import com.learning.paystack.config.PaystackConfig;
import com.learning.paystack.dto.paystack.PaystackInitRequest;
import com.learning.paystack.dto.paystack.PaystackInitResponse;
import com.learning.paystack.dto.paystack.PaystackVerifyResponse;
import com.learning.paystack.exception.PaymentException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaystackService {

    private final RestTemplate restTemplate;
    private final PaystackConfig paystackConfig;

    public PaystackInitResponse initializeTransaction(PaystackInitRequest request) {
        try {
            String url = paystackConfig.getBaseUrl() + "/transaction/initialize";
            HttpHeaders headers = createHeaders();
            HttpEntity<PaystackInitRequest> entity = new HttpEntity<>(request, headers);

            log.info("Initializing paystack transaction for email: {}", request.getEmail());
            ResponseEntity<PaystackInitResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    PaystackInitResponse.class
            );

            PaystackInitResponse responseBody = response.getBody();
            if (responseBody == null || !responseBody.isStatus()) {
                throw new PaymentException("Paystack initialization failed");
            }

            log.info("Paystack initialization completed: {}", responseBody.getData().getReference());
            return responseBody;
        } catch (HttpClientErrorException e) {
            log.info("Paystack initialization failed: {}", e.getMessage());
            throw new PaymentException("Paystack initialization failed", e);
        } catch (Exception e) {
            throw new PaymentException("Paystack initialization failed", e);
        }
    }

    public PaystackVerifyResponse verifyTransaction(String reference) {
        try {
            String url = paystackConfig.getBaseUrl() + "/transaction/verify/" + reference;
            HttpHeaders headers = createHeaders();
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            log.info("Verifying Paystack transaction: {}", reference);
            ResponseEntity<PaystackVerifyResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    PaystackVerifyResponse.class
            );

            PaystackVerifyResponse responseBody = response.getBody();
            if (responseBody == null || !responseBody.isStatus()) {
                throw new PaymentException("Failed to verify payment with Paystack");
            }

            log.info("Paystack transaction verified successfully: {}", reference);
            return responseBody;

        } catch (HttpClientErrorException e) {
            log.error("Paystack verification error: {}", e.getResponseBodyAsString());
            throw new PaymentException("Failed to verify payment: " + e.getMessage());
        } catch (Exception e) {
            log.error("Error verifying Paystack transaction", e);
            throw new PaymentException("Failed to verify payment", e);
        }
    }

    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(paystackConfig.getSecretKey());
        return headers;
    }
}
