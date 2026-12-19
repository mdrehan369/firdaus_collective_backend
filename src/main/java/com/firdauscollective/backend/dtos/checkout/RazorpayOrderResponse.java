package com.firdauscollective.backend.dtos.checkout;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = true)
public record RazorpayOrderResponse(
        Long amount,

        @JsonProperty("amount_due")
        Long amountDue,

        @JsonProperty("amount_paid")
        Long amountPaid,

        Integer attempts,

        @JsonProperty("created_at")
        Long createdAt,

        String currency,
        String entity,
        String id,
//        Map<String, String> notes,

        @JsonProperty("offer_id")
        String offerId,

        String receipt,
        String status
) {}
