package com.tomato.tomato_live.order.dto;

public record OrderTrackingUpdate(
        Long orderId,
        String status,
        Double riderLatitude,
        Double riderLongitude,
        Integer etaMinutes
) {}