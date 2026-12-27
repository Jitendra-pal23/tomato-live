
package com.tomato.tomato_live.support.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record SupportRequest(

        @NotNull
        @Positive
        Long orderId,

        @NotBlank
        String question

) {
}
