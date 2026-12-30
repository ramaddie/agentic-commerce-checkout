package com.example.demoapp.model.agenticCommerce;

import lombok.*;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.jackson.Jacksonized;

@Value
@Jacksonized
@Builder(toBuilder = true)
public class Buyer
{
    @NotBlank(message = "fullName is a required field and cannot be blank")
    private String fullName;

    @NotBlank(message = "email is a required field and cannot be blank")
    @Email(message = "email must be a valid email address")
    private String email;
}
