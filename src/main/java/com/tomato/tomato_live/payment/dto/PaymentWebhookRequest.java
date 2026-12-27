
package com.tomato.tomato_live.payment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PaymentWebhookRequest(

        @NotBlank
        String id,

        @NotBlank
        String type,

        @NotNull
        @Valid
        Data data

) {

        public record Data(

                @NotNull
                @JsonProperty("order_id")
                Long orderId,

                @NotNull
                @Positive
                BigDecimal amount

        ) {
        }
}
