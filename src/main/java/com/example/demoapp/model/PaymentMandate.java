package com.example.demoapp.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Simplified stand-in for AP2's Payment Mandate: authorization to charge a specific payment
 * instrument against an already-issued Checkout Mandate. A real AP2 Payment Mandate is a signed
 * Verifiable Credential referencing a tokenized instrument; this mock accepts a plain string
 * reference and performs no real charge.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class PaymentMandate
{
    private String id;
    private String checkoutMandateId;
    private String agentId;
    private String paymentInstrumentRef;
    private BigDecimal amount;
    private String currency;
    private Instant issuedAt;
}
