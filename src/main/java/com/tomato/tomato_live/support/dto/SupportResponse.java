
package com.tomato.tomato_live.support.dto;

public record SupportResponse(
        Long orderId,
        String question,
        String intent,
        String answer,
        String orderStatus,
        Double riderLatitude,
        Double riderLongitude,
        Integer etaMinutes
) {
}
