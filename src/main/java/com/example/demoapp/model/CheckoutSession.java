package com.example.demoapp.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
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
