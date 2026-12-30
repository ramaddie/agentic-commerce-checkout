package com.example.demoapp.model.api;

import com.example.demoapp.model.agenticCommerce.Buyer;
import com.example.demoapp.model.agenticCommerce.LineItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class CreateCheckoutSessionRequest
{
    @NotEmpty(message = "lineItems must contain at least one item")
    private List<@NotNull(message = "line items cannot be null") @Valid LineItem> lineItems;

    @NotNull(message = "buyer is a required field")
    @Valid
    private Buyer buyer;

    @NotBlank(message = "currency is a required field and cannot be blank")
    private String currency;
}
