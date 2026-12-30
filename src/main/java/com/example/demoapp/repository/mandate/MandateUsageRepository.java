package com.example.demoapp.repository.mandate;

public interface MandateUsageRepository
{
    /** True if the current caller claimed the mandate, false if it is already in use or used. */
    boolean claim(String checkoutMandateId);

    void release(String checkoutMandateId);
}
