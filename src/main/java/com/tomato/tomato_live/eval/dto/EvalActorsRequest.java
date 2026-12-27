package com.tomato.tomato_live.eval.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Max;

public record EvalActorsRequest(

        @NotNull
        @PositiveOrZero
        Integer riders,

        @NotNull
        @PositiveOrZero
        Integer restaurants,

        @NotNull
        @PositiveOrZero
        Integer customers,

        @NotNull
        @Valid
        Near near,

        @NotNull
        @Positive
        @Max(5)
        Integer rider_capacity

) {
    public record Near(
            @NotNull
            Double lat,

            @NotNull
            Double lng
    ) {}
}