package com.example.demoapp.model.idempotency;

import com.example.demoapp.model.agenticCommerce.TransactionResult;
import lombok.Builder;
import lombok.Value;

import java.time.Instant;

@Value
@Builder(toBuilder = true)
public class IdempotencyRecord
{
    String requestHash;
    TransactionResult result;
    Instant createdAt;

    public static IdempotencyRecord inProgress(String requestHash)
    {
        return IdempotencyRecord.builder()
                .requestHash(requestHash)
                .createdAt(Instant.now())
                .build();
    }

    public IdempotencyRecord completedWith(TransactionResult result)
    {
        return toBuilder().result(result).build();
    }

    public boolean isCompleted()
    {
        return result != null;
    }
}