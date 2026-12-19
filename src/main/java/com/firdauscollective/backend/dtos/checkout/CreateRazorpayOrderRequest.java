package com.firdauscollective.backend.dtos.checkout;

import com.firdauscollective.backend.utils.enums.Currency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateRazorpayOrderRequest(
        @NotNull
        @Positive
        Integer amount,

        @NotBlank
        Currency currency,

        String receipt
) {
}
