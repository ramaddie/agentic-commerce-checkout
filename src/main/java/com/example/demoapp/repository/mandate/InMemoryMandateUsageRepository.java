package com.example.demoapp.repository.mandate;

import org.springframework.stereotype.Repository;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryMandateUsageRepository implements MandateUsageRepository
{
    private final Set<String> claimed = ConcurrentHashMap.newKeySet();

    @Override
    public boolean claim(String checkoutMandateId)
    {
        return claimed.add(checkoutMandateId);
    }

    @Override
    public void release(String checkoutMandateId)
    {
        claimed.remove(checkoutMandateId);
    }
}
