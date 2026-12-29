package com.example.demoapp.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@AllArgsConstructor
@NoArgsConstructor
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
