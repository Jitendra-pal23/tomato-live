
package com.tomato.tomato_live.rider.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record RiderProfileRequest(

        @NotBlank(message = "Vehicle type is required")
        @Pattern(
                regexp = "BIKE|SCOOTER|BICYCLE",
                message = "Vehicle type must be BIKE, SCOOTER, or BICYCLE"
        )
        String vehicleType,

        @NotBlank(message = "Vehicle number is required")
        @Pattern(
                regexp = "^[A-Z0-9-]{5,30}$",
                message = "Vehicle number must contain 5-30 uppercase letters, numbers, or hyphens"
        )
        String vehicleNumber,

        @NotNull(message = "Maximum capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1")
        @Max(value = 5, message = "Capacity cannot exceed 5")
        Integer maxCapacity
) {}
