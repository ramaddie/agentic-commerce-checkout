package com.example.demoapp.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CommerceControllerIntegrationTest
{
    private static final String CHECKOUT_SESSION_REQUEST = """
            {
              "lineItems": [
                { "itemId": "sku-1", "title": "Espresso Grinder", "quantity": 1, "unitPrice": 120.00 }
              ],
              "buyer": { "fullName": "Jane Doe", "email": "jane.doe@example.com" },
              "currency": "USD"
            }
            """;

    private static final String LARGE_CHECKOUT_SESSION_REQUEST = """
            {
              "lineItems": [
                { "itemId": "sku-2", "title": "Espresso Machine", "quantity": 1, "unitPrice": 9000.00 }
              ],
              "buyer": { "fullName": "Jane Doe", "email": "jane.doe@example.com" },
              "currency": "USD"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void fullFlowApprovesWhenAmountIsUnderTheMockThreshold() throws Exception
    {
        String checkoutSessionId = createCheckoutSession(CHECKOUT_SESSION_REQUEST);
        String checkoutMandateId = issueCheckoutMandate(checkoutSessionId);

        mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/payment-mandates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .content("""
                                {
                                  "checkoutMandateId": "%s",
                                  "agentId": "agent-123",
                                  "paymentInstrumentRef": "instrument-abc"
                                }
                                """.formatted(checkoutMandateId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.amount").value(120.00));
    }

    @Test
    void declinesWhenPaymentInstrumentRefSignalsDecline() throws Exception
    {
        String checkoutSessionId = createCheckoutSession(CHECKOUT_SESSION_REQUEST);
        String checkoutMandateId = issueCheckoutMandate(checkoutSessionId);

        mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/payment-mandates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .content("""
                                {
                                  "checkoutMandateId": "%s",
                                  "agentId": "agent-123",
                                  "paymentInstrumentRef": "decline-this-card"
                                }
                                """.formatted(checkoutMandateId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DECLINED"))
                .andExpect(jsonPath("$.reason").value("Payment instrument declined the charge"));
    }

    @Test
    void declinesWhenAmountExceedsTheMockRiskThreshold() throws Exception
    {
        String checkoutSessionId = createCheckoutSession(LARGE_CHECKOUT_SESSION_REQUEST);
        String checkoutMandateId = issueCheckoutMandate(checkoutSessionId);

        mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/payment-mandates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .content("""
                                {
                                  "checkoutMandateId": "%s",
                                  "agentId": "agent-123",
                                  "paymentInstrumentRef": "instrument-abc"
                                }
                                """.formatted(checkoutMandateId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DECLINED"));
    }

    @Test
    void issuingASecondCheckoutMandateForTheSameSessionConflicts() throws Exception
    {
        String checkoutSessionId = createCheckoutSession(CHECKOUT_SESSION_REQUEST);
        issueCheckoutMandate(checkoutSessionId);

        mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/checkout-mandates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "checkoutSessionId": "%s",
                                  "agentId": "agent-123"
                                }
                                """.formatted(checkoutSessionId)))
                .andExpect(status().isConflict());
    }

    @Test
    void checkoutMandateForUnknownSessionReturnsNotFound() throws Exception
    {
        mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/checkout-mandates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "checkoutSessionId": "does-not-exist",
                                  "agentId": "agent-123"
                                }
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void checkoutSessionRequiresAtLeastOneLineItem() throws Exception
    {
        mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/checkout-sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lineItems": [],
                                  "buyer": { "fullName": "Jane Doe", "email": "jane.doe@example.com" },
                                  "currency": "USD"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    private String createCheckoutSession(String requestBody) throws Exception
    {
        MvcResult result = mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/checkout-sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    private String issueCheckoutMandate(String checkoutSessionId) throws Exception
    {
        MvcResult result = mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/checkout-mandates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "checkoutSessionId": "%s",
                                  "agentId": "agent-123"
                                }
                                """.formatted(checkoutSessionId)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.id");
    }

    @Test
    void checkoutSessionCanBeRetrievedById() throws Exception
    {
        String checkoutSessionId = createCheckoutSession(CHECKOUT_SESSION_REQUEST);

        mockMvc.perform(get(CommerceController.COMMERCE_V_1 + "/checkout-sessions/" + checkoutSessionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.total").value(120.00));
    }

    //IDEMPOTENCY TEST HELPER
    private MockHttpServletRequestBuilder payment(String key, String mandateId, String instrument)
    {
        return post(CommerceController.COMMERCE_V_1 + "/payment-mandates")
                .header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "checkoutMandateId": "%s",
                      "agentId": "agent-123",
                      "paymentInstrumentRef": "%s"
                    }
                    """.formatted(mandateId, instrument));
    }

    @Test
    void retryWithSameKeyReturnsTheOriginalTransaction() throws Exception
    {
        String mandateId = issueCheckoutMandate(createCheckoutSession(CHECKOUT_SESSION_REQUEST));
        String key = UUID.randomUUID().toString();

        String first = mockMvc.perform(payment(key, mandateId, "instrument-abc"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String second = mockMvc.perform(payment(key, mandateId, "instrument-abc"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        String firstId = JsonPath.read(first, "$.transactionId");
        String secondId = JsonPath.read(second, "$.transactionId");
        assertEquals(firstId, secondId);
    }

    @Test
    void reusingAKeyWithADifferentBodyIsRejected() throws Exception
    {
        String mandateId = issueCheckoutMandate(createCheckoutSession(CHECKOUT_SESSION_REQUEST));
        String key = UUID.randomUUID().toString();

        mockMvc.perform(payment(key, mandateId, "instrument-abc"))
                .andExpect(status().isCreated());
        mockMvc.perform(payment(key, mandateId, "instrument-xyz"))
                .andExpect(status().is(422));
    }

    @Test
    void paymentWithoutAKeyIsRejected() throws Exception
    {
        mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/payment-mandates")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            { "checkoutMandateId": "any", "agentId": "agent-123",
                              "paymentInstrumentRef": "instrument-abc" }
                            """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aPaidMandateCannotBeChargedAgainWithANewKey() throws Exception
    {
        String mandateId = issueCheckoutMandate(createCheckoutSession(CHECKOUT_SESSION_REQUEST));

        mockMvc.perform(payment(UUID.randomUUID().toString(), mandateId, "instrument-abc"))
                .andExpect(status().isCreated());
        mockMvc.perform(payment(UUID.randomUUID().toString(), mandateId, "instrument-abc"))
                .andExpect(status().isConflict());
    }

    @Test
    void aDeclinedMandateCanBeRetriedWithAnotherInstrument() throws Exception
    {
        String mandateId = issueCheckoutMandate(createCheckoutSession(CHECKOUT_SESSION_REQUEST));

        mockMvc.perform(payment(UUID.randomUUID().toString(), mandateId, "decline-this-card"))
                .andExpect(jsonPath("$.status").value("DECLINED"));
        mockMvc.perform(payment(UUID.randomUUID().toString(), mandateId, "instrument-abc"))
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    void aDifferentAgentCannotPayTheMandate() throws Exception
    {
        String mandateId = issueCheckoutMandate(createCheckoutSession(CHECKOUT_SESSION_REQUEST));

        mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/payment-mandates")
                        .header("Idempotency-Key", UUID.randomUUID().toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            { "checkoutMandateId": "%s", "agentId": "agent-999",
                              "paymentInstrumentRef": "instrument-abc" }
                            """.formatted(mandateId)))
                .andExpect(status().isForbidden());
    }

    @Test
    void aLineItemWithoutAUnitPriceIsRejected() throws Exception
    {
        mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/checkout-sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CHECKOUT_SESSION_REQUEST.replace(", \"unitPrice\": 120.00", "")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aNullLineItemIsRejected() throws Exception
    {
        mockMvc.perform(post(CommerceController.COMMERCE_V_1 + "/checkout-sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            { "lineItems": [null],
                              "buyer": { "fullName": "Jane Doe", "email": "jane.doe@example.com" },
                              "currency": "USD" }
                            """))
                .andExpect(status().isBadRequest());
    }
}
