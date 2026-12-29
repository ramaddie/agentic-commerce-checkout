package com.example.demoapp.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class Buyer
{
    @NotBlank(message = "fullName is a required field and cannot be blank")
    private String fullName;

    @NotBlank(message = "email is a required field and cannot be blank")
    @Email(message = "email must be a valid email address")
    private String email;
}
