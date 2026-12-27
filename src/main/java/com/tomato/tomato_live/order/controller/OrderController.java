
package com.tomato.tomato_live.order.controller;

import com.tomato.tomato_live.order.dto.CreateOrderRequest;
import com.tomato.tomato_live.order.dto.OrderResponse;
import com.tomato.tomato_live.order.dto.UpdateOrderStatusRequest;
import com.tomato.tomato_live.order.service.OrderService;
import com.tomato.tomato_live.order.tracking.OrderTrackingService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderTrackingService orderTrackingService;

    public OrderController(
            OrderService orderService,
            OrderTrackingService orderTrackingService) {

        this.orderService = orderService;
        this.orderTrackingService = orderTrackingService;
    }

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey,
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication) {

        OrderResponse response = orderService.createOrder(
                authentication.getName(),
                idempotencyKey,
                request
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/status")
    public ResponseEntity<OrderResponse> updateOrderStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request,
            Authentication authentication) {

        OrderResponse response = orderService.updateOrderStatus(
                id,
                authentication.getName(),
                request.status()
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<OrderResponse> getOrderById(
            @PathVariable Long id,
            Authentication authentication) {

        OrderResponse response = orderService.getOrderById(
                id,
                authentication.getName()
        );

        return ResponseEntity.ok(response);
    }

    // Live order tracking using Server-Sent Events
    @GetMapping(value = "/{id}/track",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter trackOrder(
            @PathVariable Long id,
            Authentication authentication) {

        return orderTrackingService.trackOrder(
                id,
                authentication.getName()
        );
    }
}
