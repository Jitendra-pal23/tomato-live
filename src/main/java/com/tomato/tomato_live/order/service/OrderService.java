
package com.tomato.tomato_live.order.service;

import com.tomato.tomato_live.auth.entity.Role;
import com.tomato.tomato_live.auth.entity.User;
import com.tomato.tomato_live.auth.repository.UserRepository;
import com.tomato.tomato_live.dispatch.event.OrderReadyEvent;
import com.tomato.tomato_live.dispatch.service.DispatchEventPublisher;
import com.tomato.tomato_live.order.dto.CreateOrderRequest;
import com.tomato.tomato_live.order.dto.OrderResponse;
import com.tomato.tomato_live.order.entity.Order;
import com.tomato.tomato_live.order.entity.OrderStatus;
import com.tomato.tomato_live.order.repository.OrderRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {

    private final OrderRepository orderRepository;

    private final DispatchEventPublisher dispatchEventPublisher;
    private final UserRepository userRepository;

    public OrderService(
            OrderRepository orderRepository,
            UserRepository userRepository, DispatchEventPublisher dispatchEventPublisher) {
        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.dispatchEventPublisher = dispatchEventPublisher;
    }

    @Transactional
    public OrderResponse createOrder(
            String customerEmail,
            String idempotencyKey,
            CreateOrderRequest request) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key header is required"
            );
        }

        if (idempotencyKey.length() > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Idempotency-Key cannot exceed 100 characters"
            );
        }

        User customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException("Customer not found")
                );

        if (customer.getRole() != Role.CUSTOMER) {
            throw new IllegalArgumentException(
                    "Only customers can place orders"
            );
        }

        // Check whether this request was already processed.
        var existingOrder = orderRepository
                .findByCustomer_IdAndIdempotencyKey(
                        customer.getId(),
                        idempotencyKey
                );

        if (existingOrder.isPresent()) {

            Order order = existingOrder.get();

            if (!order.getRestaurantId().equals(request.restaurantId())
                    || order.getTotal().compareTo(request.total()) != 0
                    || !java.util.Objects.equals(
                    order.getPickupLatitude(), request.pickupLatitude())
                    || !java.util.Objects.equals(
                    order.getPickupLongitude(), request.pickupLongitude())
                    || !java.util.Objects.equals(
                    order.getDeliveryLatitude(), request.deliveryLatitude())
                    || !java.util.Objects.equals(
                    order.getDeliveryLongitude(), request.deliveryLongitude())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency-Key was already used with different order details"
                );
            }

            return toOrderResponse(order);
        }

        User restaurant = userRepository.findById(request.restaurantId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Restaurant not found")
                );

        if (restaurant.getRole() != Role.RESTAURANT) {
            throw new IllegalArgumentException("Invalid restaurant account");
        }

        Order order = new Order();
        order.setCustomer(customer);
        order.setRestaurantId(restaurant.getId());
        order.setTotal(request.total());
        order.setPickupLatitude(request.pickupLatitude());
        order.setPickupLongitude(request.pickupLongitude());
        order.setDeliveryLatitude(request.deliveryLatitude());
        order.setDeliveryLongitude(request.deliveryLongitude());
        order.setStatus(OrderStatus.PLACED);
        order.setIdempotencyKey(idempotencyKey);

        Order savedOrder = orderRepository.save(order);

        return toOrderResponse(savedOrder);
    }

    private OrderResponse toOrderResponse(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getCustomer().getId(),
                order.getRestaurantId(),
                order.getTotal(),
                order.getStatus().name(),
                order.getCreatedAt()
        );
    }


    @Transactional
    public OrderResponse updateOrderStatus(
            Long orderId,
            String userEmail,
            OrderStatus newStatus) {

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found")
                );

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        // Restaurant can accept and prepare its own orders.
        if (user.getRole() == Role.RESTAURANT) {

            if (!order.getRestaurantId().equals(user.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot update another restaurant's order"
                );
            }

            if (order.getStatus() == OrderStatus.PLACED
                    && newStatus == OrderStatus.ACCEPTED) {

                order.setStatus(OrderStatus.ACCEPTED);

            } else if (order.getStatus() == OrderStatus.ACCEPTED
                    && newStatus == OrderStatus.READY) {

                order.setStatus(OrderStatus.READY);

            } else {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid order status transition"
                );
            }

        } else if (user.getRole() == Role.CUSTOMER) {

            // Customer can cancel only their own order before acceptance.
            if (!order.getCustomer().getId().equals(user.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot cancel another customer's order"
                );
            }

            if (order.getStatus() != OrderStatus.PLACED
                    || newStatus != OrderStatus.CANCELLED) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Order cannot be cancelled at this stage"
                );
            }

            order.setStatus(OrderStatus.CANCELLED);

        } else if (user.getRole() == Role.RIDER) {

            // Only the assigned rider can update this order.
            if (order.getAssignedRider() == null ||
                    !order.getAssignedRider().getUser().getId().equals(user.getId())) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You are not the assigned rider for this order"
                );
            }

            // Rider can pick up an order only when it is READY.
            if (order.getStatus() == OrderStatus.READY &&
                    newStatus == OrderStatus.PICKED_UP) {

                order.setStatus(OrderStatus.PICKED_UP);

                // Rider can deliver an order only after pickup.
            } else if (order.getStatus() == OrderStatus.PICKED_UP &&
                    newStatus == OrderStatus.DELIVERED) {

                order.setStatus(OrderStatus.DELIVERED);

                // Free one rider capacity slot.
                var riderProfile = order.getAssignedRider();
                riderProfile.setCurrentOrders(
                        riderProfile.getCurrentOrders() - 1
                );

            } else {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid rider order status transition"
                );
            }

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to update this order"
            );
        }

        Order updatedOrder = orderRepository.save(order);
        if (newStatus == OrderStatus.READY) {
            dispatchEventPublisher.publishOrderReadyEvent(
                    new OrderReadyEvent(order.getId())
            );
        }

        return toOrderResponse(updatedOrder);
    }


    @Transactional
    public OrderResponse getOrderById(Long orderId, String userEmail) {

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found")
                );

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Order not found"
                        )
                );

        // Admin can view any order.
        if (user.getRole() == Role.ADMIN) {
            return toOrderResponse(order);
        }

        // Customer can view only their own orders.
        if (user.getRole() == Role.CUSTOMER) {

            if (!order.getCustomer().getId().equals(user.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot view another customer's order"
                );
            }

            // Restaurant can view only its own orders.
        } else if (user.getRole() == Role.RESTAURANT) {

            if (!order.getRestaurantId().equals(user.getId())) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot view another restaurant's order"
                );
            }

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not allowed to view this order"
            );
        }

        return toOrderResponse(order);
    }


}
