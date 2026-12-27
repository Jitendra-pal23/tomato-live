
package com.tomato.tomato_live.payment.service;

import com.tomato.tomato_live.order.entity.Order;
import com.tomato.tomato_live.order.repository.OrderRepository;
import com.tomato.tomato_live.payment.dto.PaymentWebhookRequest;
import com.tomato.tomato_live.payment.entity.PaymentEvent;
import com.tomato.tomato_live.payment.entity.PaymentStatus;
import com.tomato.tomato_live.payment.repository.PaymentEventRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;

@Service
public class PaymentWebhookService {

    private final PaymentEventRepository paymentEventRepository;
    private final OrderRepository orderRepository;

    public PaymentWebhookService(
            PaymentEventRepository paymentEventRepository,
            OrderRepository orderRepository) {

        this.paymentEventRepository = paymentEventRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional
    public boolean processPaymentEvent(PaymentWebhookRequest request) {

        // Ignore duplicate webhook events.
        if (paymentEventRepository.existsByEventId(request.id())) {
            return false;
        }

        if (!"payment.succeeded".equals(request.type())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported payment event type"
            );
        }

        Long orderId = request.data().orderId();

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        // Verify payment amount against the actual order total.
        if (request.data().amount().compareTo(order.getTotal()) != 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Payment amount does not match order total"
            );
        }

        // Do not overwrite an already paid order.
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order is already paid"
            );
        }

        order.setPaymentStatus(PaymentStatus.PAID);
        orderRepository.save(order);

        PaymentEvent event = new PaymentEvent();
        event.setEventId(request.id());
        event.setOrderId(orderId);
        event.setStatus(PaymentStatus.PAID.name());
        event.setReceivedAt(LocalDateTime.now());

        paymentEventRepository.save(event);

        return true;
    }
}
