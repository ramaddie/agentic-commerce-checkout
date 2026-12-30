package com.example.demoapp.repository.idempotency;

import com.example.demoapp.model.agenticCommerce.TransactionResult;
import com.example.demoapp.model.idempotency.IdempotencyRecord;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryIdempotencyRepository implements IdempotencyRepository
{
    private final Map<String, IdempotencyRecord> records = new ConcurrentHashMap<>();

    @Override
    public Optional<IdempotencyRecord> claim(String key, String requestHash)
    {
        return Optional.ofNullable(records.putIfAbsent(key, IdempotencyRecord.inProgress(requestHash)));
    }

    @Override
    public void complete(String key, TransactionResult result)
    {
        records.computeIfPresent(key, (k, record) -> record.completedWith(result));
    }

    @Override
    public void release(String key)
    {
        records.remove(key);
    }
}
