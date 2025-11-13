package com.learning.paystack.dto;

import com.learning.paystack.entity.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {

    private Long id;
    private String reference;
    private String email;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus status;
    private String authorizationUrl;
    private String accessCode;
    private LocalDateTime createdAt;
}
