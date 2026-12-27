
package com.tomato.tomato_live.rider.dto;

public record RiderProfileResponse(
        Long id,
        Long userId,
        String name,
        String email,
        String vehicleType,
        String vehicleNumber,
        Integer maxCapacity,
        Integer currentOrders,
        Boolean available
) {}
