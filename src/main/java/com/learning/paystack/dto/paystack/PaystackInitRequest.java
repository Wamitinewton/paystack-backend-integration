package com.learning.paystack.dto.paystack;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaystackInitRequest {

    private String email;

    private String amount;

    private String currency;

    private String reference;

    @JsonProperty("callback_url")
    private String callbackUrl;

    private String metadata;
}
