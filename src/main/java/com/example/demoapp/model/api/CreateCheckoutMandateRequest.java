package com.example.demoapp.model.api;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class CreateCheckoutMandateRequest
{
    @NotBlank(message = "checkoutSessionId is a required field and cannot be blank")
    private String checkoutSessionId;

    @NotBlank(message = "agentId is a required field and cannot be blank")
    private String agentId;
}
