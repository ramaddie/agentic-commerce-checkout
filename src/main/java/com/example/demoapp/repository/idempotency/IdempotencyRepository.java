package com.example.demoapp.repository.idempotency;

import com.example.demoapp.model.agenticCommerce.TransactionResult;
import com.example.demoapp.model.idempotency.IdempotencyRecord;

import java.util.Optional;

public interface IdempotencyRepository
{
    /** Empty means current thread has claimed the key. Otherwise returns the record already there. */
    Optional<IdempotencyRecord> claim(String key, String requestHash);

    void complete(String key, TransactionResult result);

    void release(String key);
}
