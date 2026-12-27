
package com.tomato.tomato_live.dispatch.service;

import com.tomato.tomato_live.dispatch.event.OrderReadyEvent;
import com.tomato.tomato_live.order.entity.Order;
import com.tomato.tomato_live.order.entity.OrderStatus;
import com.tomato.tomato_live.order.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WaitingOrderDispatchService {

    private static final Logger log =
            LoggerFactory.getLogger(WaitingOrderDispatchService.class);

    private final OrderRepository orderRepository;
    private final DispatchEventPublisher dispatchEventPublisher;

    public WaitingOrderDispatchService(
            OrderRepository orderRepository,
            DispatchEventPublisher dispatchEventPublisher) {
        this.orderRepository = orderRepository;
        this.dispatchEventPublisher = dispatchEventPublisher;
    }

    public void retryWaitingOrders() {

        List<Order> waitingOrders =
                orderRepository.findByStatusAndAssignedRiderIsNullAndPickupLatitudeIsNotNullAndPickupLongitudeIsNotNull(
                        OrderStatus.READY
                );

        for (Order order : waitingOrders) {
            try {
                dispatchEventPublisher.publishOrderReadyEvent(
                        new OrderReadyEvent(order.getId())
                );

                log.info("Retrying dispatch for waiting order ID: {}",
                        order.getId());

            } catch (Exception exception) {
                log.error("Could not publish dispatch retry for order ID: {}",
                        order.getId(), exception);
            }
        }
    }
}
