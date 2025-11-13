package com.learning.paystack.dto.paystack;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaystackInitResponse {

    private boolean status;

    private String message;

    private PaystackInitData data;


    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaystackInitData {

        @JsonProperty("authorization_url")
        private String authorizationUrl;

        @JsonProperty("access_code")
        private String accessCode;

        private String reference;
    }
}
