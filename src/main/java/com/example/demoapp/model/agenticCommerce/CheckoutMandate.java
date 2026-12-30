package com.example.demoapp.model.agenticCommerce;

import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Simplified stand-in for AP2's Checkout Mandate: a record that the agent and merchant agreed on
 * the cart's contents and price. A real AP2 Checkout Mandate is a signed Verifiable Credential;
 * this is a plain in-memory object with no cryptographic proof attached.
 */
@Value
@Builder(toBuilder = true)
public class CheckoutMandate
{
    private String id;
    private String checkoutSessionId;
    private String agentId;
    private BigDecimal authorizedAmount;
    private String currency;
    private Instant issuedAt;
}
