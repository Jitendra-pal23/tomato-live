
package com.tomato.tomato_live.order.dto;

import com.tomato.tomato_live.order.entity.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(

        @NotNull(message = "Order status is required")
        OrderStatus status

) {
}
