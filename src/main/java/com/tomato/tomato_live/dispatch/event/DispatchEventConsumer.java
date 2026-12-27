
package com.tomato.tomato_live.dispatch.event;

import com.tomato.tomato_live.dispatch.config.DispatchRabbitConfig;
import com.tomato.tomato_live.dispatch.service.DispatchOfferService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class DispatchEventConsumer {

    private final DispatchOfferService dispatchOfferService;

    public DispatchEventConsumer(
            DispatchOfferService dispatchOfferService) {
        this.dispatchOfferService = dispatchOfferService;
    }

    @RabbitListener(queues = DispatchRabbitConfig.DISPATCH_QUEUE)
    public void handleOrderReady(Long orderId) {

        System.out.println(
                "Processing dispatch for Order ID: " + orderId
        );

        dispatchOfferService.createOfferForOrder(orderId);
    }
}
