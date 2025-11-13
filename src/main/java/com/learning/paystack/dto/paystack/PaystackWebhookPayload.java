package com.learning.paystack.dto.paystack;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaystackWebhookPayload {

    private String event;

    private Map<String, Object> data;
}
