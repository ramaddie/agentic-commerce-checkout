package com.example.demoapp.controller;

import com.example.demoapp.model.agenticCommerce.CheckoutMandate;
import com.example.demoapp.model.agenticCommerce.CheckoutSession;
import com.example.demoapp.model.api.CreateCheckoutMandateRequest;
import com.example.demoapp.model.api.CreateCheckoutSessionRequest;
import com.example.demoapp.model.api.CreatePaymentMandateRequest;
import com.example.demoapp.model.agenticCommerce.TransactionResult;
import com.example.demoapp.service.CommerceTransactionService;
import com.example.demoapp.service.IdempotencyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * MOCK - not spec-compliant. Exposes a simplified UCP-checkout-shaped surface handing off to an
 * AP2-mandate-shaped transaction flow, for tinkering with what an agentic-commerce transaction API
 * might look like. Mandates here are plain in-memory records with no cryptographic signing or
 * verification - see {@link com.example.demoapp.service.CommerceTransactionService}.
 */
@RestController
@RequestMapping(CommerceController.COMMERCE_V_1)
@RequiredArgsConstructor
public class CommerceController
{
    public static final String COMMERCE_V_1 = "/commerce/v1";

    private final CommerceTransactionService commerceTransactionService;
    private final IdempotencyService idempotencyService;

    @PostMapping("/checkout-sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutSession createCheckoutSession(@RequestBody @Valid CreateCheckoutSessionRequest request)
    {
        return commerceTransactionService.createCheckoutSession(request);
    }

    @GetMapping("/checkout-sessions/{checkoutSessionId}")
    public CheckoutSession getCheckoutSession(@PathVariable String checkoutSessionId)
    {
        return commerceTransactionService.getCheckoutSession(checkoutSessionId);
    }

    @PostMapping("/checkout-mandates")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckoutMandate issueCheckoutMandate(@RequestBody @Valid CreateCheckoutMandateRequest request)
    {
        return commerceTransactionService.issueCheckoutMandate(request);
    }

    @PostMapping("/payment-mandates")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResult issuePaymentMandate(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody @Valid CreatePaymentMandateRequest request)
    {
        return idempotencyService.execute(
                request.getAgentId(),
                idempotencyKey,
                request,
                () -> commerceTransactionService.issuePaymentMandateAndProcess(request));
    }

    @GetMapping("/transactions/{transactionId}")
    public TransactionResult getTransaction(@PathVariable String transactionId)
    {
        return commerceTransactionService.getTransactionResult(transactionId);
    }
}
