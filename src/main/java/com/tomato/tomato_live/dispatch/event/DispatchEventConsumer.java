
package com.tomato.tomato_live.dispatch.event;

import com.tomato.tomato_live.dispatch.config.DispatchRabbitConfig;
import com.tomato.tomato_live.dispatch.service.DispatchOfferService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class DispatchEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(DispatchEventConsumer.class);

    private final DispatchOfferService dispatchOfferService;

    public DispatchEventConsumer(
            DispatchOfferService dispatchOfferService) {
        this.dispatchOfferService = dispatchOfferService;
    }

    @RabbitListener(queues = DispatchRabbitConfig.DISPATCH_QUEUE)
    public void handleOrderReady(Long orderId) {

        log.info("Processing dispatch for Order ID: {}", orderId);

        try {
            dispatchOfferService.createOfferForOrder(orderId);

        } catch (ResponseStatusException exception) {

            // A 4xx means the message is outdated (the order moved on or is
            // gone). Retrying cannot succeed, so drop it.
            if (exception.getStatusCode().is4xxClientError()) {
                log.warn("Dropping dispatch for order {}: {}",
                        orderId, exception.getReason());
                return;
            }

            if (exception.getStatusCode() == HttpStatus.SERVICE_UNAVAILABLE) {
                log.warn(
                        "No eligible riders for order {}. Waiting for a rider to come online.",
                        orderId
                );
                return;
            }

            throw exception;
        }
    }
}
