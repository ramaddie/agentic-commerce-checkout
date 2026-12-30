package com.example.demoapp.model.agenticCommerce;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;

@Value
@Jacksonized
@Builder(toBuilder = true)
public class LineItem
{
    @NotBlank(message = "itemId is a required field and cannot be blank")
    private String itemId;

    @NotBlank(message = "title is a required field and cannot be blank")
    private String title;

    @Min(value = 1, message = "quantity must be at least 1")
    private int quantity;

    @DecimalMin(value = "0.0", inclusive = false, message = "unitPrice must be greater than 0")
    @NotNull(message = "unitPrice is a required field")
    private BigDecimal unitPrice;
}
