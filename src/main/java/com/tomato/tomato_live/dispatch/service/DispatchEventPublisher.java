
package com.tomato.tomato_live.dispatch.service;

import com.tomato.tomato_live.dispatch.config.DispatchRabbitConfig;
import com.tomato.tomato_live.dispatch.event.OrderReadyEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class DispatchEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public DispatchEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // Inside a transaction, publish only after commit. Otherwise the consumer
    // can read the order before it is READY and drop the message as outdated.
    public void publishOrderReadyEvent(OrderReadyEvent event) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            send(event);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        send(event);
                    }
                });
    }

    private void send(OrderReadyEvent event) {

        rabbitTemplate.convertAndSend(
                DispatchRabbitConfig.DISPATCH_EXCHANGE,
                DispatchRabbitConfig.DISPATCH_ROUTING_KEY,
                event.orderId()
        );
    }
}
