package com.example.demoapp.model.exceptions;

public class CommerceForbiddenException extends RuntimeException
{
    public CommerceForbiddenException(String message)
    {
        super(message);
    }
}
