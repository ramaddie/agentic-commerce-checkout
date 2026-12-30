package com.example.demoapp.model.exceptions;

public class IdempotencyKeyReuseException extends RuntimeException
{
    public IdempotencyKeyReuseException(String message)
    {
        super(message);
    }
}