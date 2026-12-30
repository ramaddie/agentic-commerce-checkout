package com.example.demoapp.service;

import com.example.demoapp.model.agenticCommerce.TransactionResult;
import com.example.demoapp.model.exceptions.CommerceConflictException;
import com.example.demoapp.model.exceptions.IdempotencyKeyReuseException;
import com.example.demoapp.model.idempotency.IdempotencyRecord;
import com.example.demoapp.repository.idempotency.IdempotencyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class IdempotencyService
{
    private final IdempotencyRepository repository;
    private final ObjectMapper objectMapper;

    public TransactionResult execute(String agentId, String idempotencyKey, Object request,
                                     Supplier<TransactionResult> action)
    {
        if (idempotencyKey.isBlank())
        {
            throw new IdempotencyKeyReuseException("Idempotency-Key header cannot be blank");
        }
        String key = agentId + ":" + idempotencyKey;
        String requestHash = hash(request);

        Optional<IdempotencyRecord> existing = repository.claim(key, requestHash);
        if (existing.isPresent())
        {
            return replay(existing.get(), requestHash);
        }

        TransactionResult result;
        try
        {
            result = action.get();
        }
        catch (RuntimeException e)
        {
            repository.release(key);
            throw e;
        }

        repository.complete(key, result);
        return result;
    }

    private TransactionResult replay(IdempotencyRecord record, String requestHash)
    {
        if (!record.getRequestHash().equals(requestHash))
        {
            throw new IdempotencyKeyReuseException("Idempotency key was already used with a different request");
        }
        if (!record.isCompleted())
        {
            throw new CommerceConflictException("A request with this idempotency key is still being processed");
        }
        return record.getResult();
    }

    private String hash(Object request)
    {
        try
        {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(objectMapper.writeValueAsBytes(request));
            return HexFormat.of().formatHex(digest);
        }
        catch (NoSuchAlgorithmException e)
        {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
