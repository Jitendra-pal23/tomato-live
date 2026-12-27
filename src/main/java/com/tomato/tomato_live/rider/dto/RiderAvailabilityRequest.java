
package com.tomato.tomato_live.rider.dto;

import jakarta.validation.constraints.NotNull;

public record RiderAvailabilityRequest(

        @NotNull(message = "Availability status is required")
        Boolean available

) {}
