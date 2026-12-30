package com.example.demoapp.model.agenticCommerce;

import lombok.Value;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.Instant;

@Value
@Builder(toBuilder = true)
public class TransactionResult
{
    private String transactionId;
    private String paymentMandateId;
    private TransactionStatus status;
    private String reason;
    private BigDecimal amount;
    private String currency;
    private Instant processedAt;
}
