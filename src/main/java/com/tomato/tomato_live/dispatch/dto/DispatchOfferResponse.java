
package com.tomato.tomato_live.dispatch.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DispatchOfferResponse(

        Long offerId,

        Long orderId,

        Long restaurantId,

        BigDecimal total,

        String status,

        LocalDateTime expiresAt

) {}
