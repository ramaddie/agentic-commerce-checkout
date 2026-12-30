package com.example.demoapp.model.agenticCommerce;

import lombok.*;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;
import java.util.List;

@Value
@Builder(toBuilder = true)
public class CheckoutSession
{
    private String id;
    private List<LineItem> lineItems;
    private Buyer buyer;
    private String currency;
    private BigDecimal subtotal;
    private BigDecimal total;
    private CheckoutSessionStatus status;
}
