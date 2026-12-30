package com.example.demoapp.service;

import com.example.demoapp.model.agenticCommerce.CheckoutMandate;
import com.example.demoapp.model.agenticCommerce.CheckoutSession;
import com.example.demoapp.model.agenticCommerce.CheckoutSessionStatus;
import com.example.demoapp.model.exceptions.CommerceConflictException;
import com.example.demoapp.model.exceptions.CommerceForbiddenException;
import com.example.demoapp.model.exceptions.CommerceResourceNotFoundException;
import com.example.demoapp.model.api.CreateCheckoutMandateRequest;
import com.example.demoapp.model.api.CreateCheckoutSessionRequest;
import com.example.demoapp.model.api.CreatePaymentMandateRequest;
import com.example.demoapp.model.agenticCommerce.LineItem;
import com.example.demoapp.model.agenticCommerce.PaymentMandate;
import com.example.demoapp.model.agenticCommerce.TransactionResult;
import com.example.demoapp.model.agenticCommerce.TransactionStatus;
import com.example.demoapp.repository.mandate.MandateUsageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * MOCK / NOT ACTUALLY SPEC-COMPLIANT In-memory only; state does not survive a restart
 * and none of the mandates issued here carry real cryptographic proof of consent.
 */
@Service
@RequiredArgsConstructor
public class CommerceTransactionService
{
    /** Declines any payment mandate above this amount, so the decline path is easy to demo. */
    private static final BigDecimal DECLINE_ABOVE_AMOUNT = new BigDecimal("5000.00");

    /** Declines any payment instrument reference starting with this prefix, for explicit testing. */
    private static final String DECLINE_INSTRUMENT_PREFIX = "decline-";

    private final Map<String, CheckoutSession> checkoutSessions = new ConcurrentHashMap<>();
    private final Map<String, CheckoutMandate> checkoutMandates = new ConcurrentHashMap<>();
    private final Map<String, PaymentMandate> paymentMandates = new ConcurrentHashMap<>();
    private final Map<String, TransactionResult> transactionResults = new ConcurrentHashMap<>();

    private final MandateUsageRepository mandateUsageRepository;

    public CheckoutSession createCheckoutSession(CreateCheckoutSessionRequest request)
    {
        BigDecimal subtotal = request.getLineItems().stream()
                .map(this::lineItemTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        CheckoutSession session = CheckoutSession.builder()
                .id(newId("checkout"))
                .lineItems(List.copyOf(request.getLineItems()))
                .buyer(request.getBuyer())
                .currency(request.getCurrency())
                .subtotal(subtotal)
                .total(subtotal)
                .status(CheckoutSessionStatus.OPEN)
                .build();

        checkoutSessions.put(session.getId(), session);
        return session;
    }

    public CheckoutSession getCheckoutSession(String checkoutSessionId)
    {
        CheckoutSession session = checkoutSessions.get(checkoutSessionId);
        if (session == null)
        {
            throw new CommerceResourceNotFoundException("No checkout session found with id " + checkoutSessionId);
        }
        return session;
    }

    public CheckoutMandate issueCheckoutMandate(CreateCheckoutMandateRequest request)
    {
        CheckoutSession session = getCheckoutSession(request.getCheckoutSessionId());

        if (session.getStatus() != CheckoutSessionStatus.OPEN)
        {
            throw new CommerceConflictException(
                    "Checkout session " + session.getId() + " already has a mandate issued against it");
        }

        CheckoutSession updated = session.toBuilder()
                .status(CheckoutSessionStatus.MANDATE_ISSUED)
                .build();

        // only succeeds if the session hasn't changed since we read it
        if (!checkoutSessions.replace(session.getId(), session, updated))
        {
            throw new CommerceConflictException(
                    "Checkout session " + session.getId() + " already has a mandate issued against it");
        }

        CheckoutMandate mandate = CheckoutMandate.builder()
                .id(newId("checkout-mandate"))
                .checkoutSessionId(session.getId())
                .agentId(request.getAgentId())
                .authorizedAmount(session.getTotal())
                .currency(session.getCurrency())
                .issuedAt(Instant.now())
                .build();

        checkoutMandates.put(mandate.getId(), mandate);
        return mandate;
    }

    public CheckoutMandate getCheckoutMandate(String checkoutMandateId)
    {
        CheckoutMandate mandate = checkoutMandates.get(checkoutMandateId);
        if (mandate == null)
        {
            throw new CommerceResourceNotFoundException("No checkout mandate found with id " + checkoutMandateId);
        }
        return mandate;
    }

    public TransactionResult issuePaymentMandateAndProcess(CreatePaymentMandateRequest request)
    {
        CheckoutMandate checkoutMandate = getCheckoutMandate(request.getCheckoutMandateId());

        if (!checkoutMandate.getAgentId().equals(request.getAgentId()))
        {
            throw new CommerceForbiddenException("This agent cannot pay against this checkout mandate");
        }

        // claim the mandate before doing anything with money
        if (!mandateUsageRepository.claim(checkoutMandate.getId()))
        {
            throw new CommerceConflictException(
                    "Checkout mandate " + checkoutMandate.getId() + " has already been used");
        }

        boolean approved = false;
        try
        {
            PaymentMandate paymentMandate = PaymentMandate.builder()
                    .id(newId("payment-mandate"))
                    .checkoutMandateId(checkoutMandate.getId())
                    .agentId(request.getAgentId())
                    .paymentInstrumentRef(request.getPaymentInstrumentRef())
                    .amount(checkoutMandate.getAuthorizedAmount())
                    .currency(checkoutMandate.getCurrency())
                    .issuedAt(Instant.now())
                    .build();
            paymentMandates.put(paymentMandate.getId(), paymentMandate);

            TransactionResult result = processTransaction(paymentMandate);
            transactionResults.put(result.getTransactionId(), result);

            approved = result.getStatus() == TransactionStatus.APPROVED;
            return result;
        }
        finally
        {
            // give the mandate back unless the payment was approved
            if (!approved)
            {
                mandateUsageRepository.release(checkoutMandate.getId());
            }
        }
    }

    public TransactionResult getTransactionResult(String transactionId)
    {
        TransactionResult result = transactionResults.get(transactionId);
        if (result == null)
        {
            throw new CommerceResourceNotFoundException("No transaction found with id " + transactionId);
        }
        return result;
    }

    private TransactionResult processTransaction(PaymentMandate paymentMandate)
    {
        String declineReason = null;
        if (paymentMandate.getPaymentInstrumentRef().startsWith(DECLINE_INSTRUMENT_PREFIX))
        {
            declineReason = "Payment instrument declined the charge";
        }
        else if (paymentMandate.getAmount().compareTo(DECLINE_ABOVE_AMOUNT) > 0)
        {
            declineReason = "Amount exceeds the mock risk threshold of " + DECLINE_ABOVE_AMOUNT;
        }

        return TransactionResult.builder()
                .transactionId(newId("txn"))
                .paymentMandateId(paymentMandate.getId())
                .status(declineReason == null ? TransactionStatus.APPROVED : TransactionStatus.DECLINED)
                .reason(declineReason)
                .amount(paymentMandate.getAmount())
                .currency(paymentMandate.getCurrency())
                .processedAt(Instant.now())
                .build();
    }

    private BigDecimal lineItemTotal(LineItem lineItem)
    {
        return lineItem.getUnitPrice().multiply(BigDecimal.valueOf(lineItem.getQuantity()));
    }

    private static String newId(String prefix)
    {
        return prefix + "_" + UUID.randomUUID();
    }
}
