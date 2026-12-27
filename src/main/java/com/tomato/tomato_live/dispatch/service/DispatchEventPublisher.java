
package com.tomato.tomato_live.dispatch.service;

import com.tomato.tomato_live.dispatch.config.DispatchRabbitConfig;
import com.tomato.tomato_live.dispatch.event.OrderReadyEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class DispatchEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public DispatchEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publishOrderReadyEvent(OrderReadyEvent event) {

        rabbitTemplate.convertAndSend(
                DispatchRabbitConfig.DISPATCH_EXCHANGE,
                DispatchRabbitConfig.DISPATCH_ROUTING_KEY,
                event.orderId()
        );
    }
}
