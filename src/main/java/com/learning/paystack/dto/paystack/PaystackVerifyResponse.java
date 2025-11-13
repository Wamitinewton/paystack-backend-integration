package com.learning.paystack.dto.paystack;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaystackVerifyResponse {

    private boolean status;
    private String message;
    private PaystackVerifyData data;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaystackVerifyData {

        private Long id;
        private String reference;
        private String email;
        private BigDecimal amount;
        private String currency;
        private String status;

        @JsonProperty("paid_at")
        private LocalDateTime paidAt;

        @JsonProperty("created_at")
        private LocalDateTime createdAt;

        private String channel;

        private Map<String, Object> metadata;
    }
}
