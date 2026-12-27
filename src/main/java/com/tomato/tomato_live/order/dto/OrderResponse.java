
package com.tomato.tomato_live.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderResponse(
        Long id,
        Long customerId,
        Long restaurantId,
        BigDecimal total,
        String status,
        LocalDateTime createdAt
) {
}
