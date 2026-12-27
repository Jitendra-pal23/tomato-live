
package com.tomato.tomato_live.support.service;

import com.tomato.tomato_live.auth.entity.User;
import com.tomato.tomato_live.auth.repository.UserRepository;
import com.tomato.tomato_live.order.dto.OrderTrackingUpdate;
import com.tomato.tomato_live.order.entity.Order;
import com.tomato.tomato_live.order.repository.OrderRepository;
import com.tomato.tomato_live.order.tracking.OrderTrackingService;
import com.tomato.tomato_live.support.dto.SupportRequest;
import com.tomato.tomato_live.support.dto.SupportResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class SupportService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final OrderTrackingService orderTrackingService;

    public SupportService(
            OrderRepository orderRepository,
            UserRepository userRepository,
            OrderTrackingService orderTrackingService) {

        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.orderTrackingService = orderTrackingService;
    }

    @Transactional(readOnly = true)
    public SupportResponse answerQuestion(
            String customerEmail,
            SupportRequest request) {

        User customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Customer not found"));

        Order order = orderRepository.findByIdAndCustomer_Id(
                        request.orderId(), customer.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Order not found"));

        OrderTrackingUpdate tracking =
                orderTrackingService.getTrackingUpdate(
                        order.getId(), customer.getId());

        String question = request.question()
                .toLowerCase(Locale.ROOT);

        String intent;
        String answer;

        String status = order.getStatus().name();

        if (question.contains("late")
                || question.contains("delay")
                || question.contains("delayed")
                || question.contains("why")) {

            intent = "DELAY";
            answer = getDelayAnswer(status, tracking);

        } else if (question.contains("where")
                || question.contains("track")
                || question.contains("location")) {

            intent = "TRACKING";
            answer = getTrackingAnswer(status, tracking);

        } else {

            intent = "STATUS";
            answer = getStatusAnswer(status);
        }

        return new SupportResponse(
                order.getId(),
                request.question(),
                intent,
                answer,
                status,
                tracking.riderLatitude(),
                tracking.riderLongitude(),
                tracking.etaMinutes()
        );
    }

    private String getTrackingAnswer(
            String status,
            OrderTrackingUpdate tracking) {

        if (status.equals("DELIVERED")) {
            return "Your order has been delivered.";
        }

        if (status.equals("CANCELLED")) {
            return "Your order has been cancelled.";
        }

        if (tracking.riderLatitude() != null
                && tracking.riderLongitude() != null) {

            String answer = "Your order is currently " + status
                    + ". Your rider's latest location is available.";

            if (tracking.etaMinutes() != null) {
                answer += " Estimated arrival time is approximately "
                        + tracking.etaMinutes() + " minutes.";
            }

            return answer;
        }

        return "Your order is currently " + status
                + ". Rider location is not available yet.";
    }

    private String getDelayAnswer(
            String status,
            OrderTrackingUpdate tracking) {

        return switch (status) {
            case "PLACED" ->
                    "Your order is placed and is awaiting restaurant confirmation.";

            case "ACCEPTED" ->
                    "The restaurant has accepted your order and is preparing it.";

            case "READY" ->
                    "Your order is ready. It may be waiting for rider pickup.";

            case "PICKED_UP" -> {
                if (tracking.etaMinutes() != null) {
                    yield "Your order has been picked up. The estimated arrival time is approximately "
                            + tracking.etaMinutes() + " minutes.";
                }
                yield "Your order has been picked up and is on its way. The latest ETA is unavailable.";
            }

            case "DELIVERED" ->
                    "Your order has already been delivered.";

            case "CANCELLED" ->
                    "Your order has been cancelled.";

            default ->
                    "I cannot determine the exact reason for the delay from the available order information.";
        };
    }

    private String getStatusAnswer(String status) {

        return switch (status) {
            case "PLACED" -> "Your order has been placed.";
            case "ACCEPTED" -> "The restaurant has accepted your order.";
            case "READY" -> "Your order is ready for rider pickup.";
            case "PICKED_UP" -> "The rider has picked up your order.";
            case "DELIVERED" -> "Your order has been delivered.";
            case "CANCELLED" -> "Your order has been cancelled.";
            default -> "Your current order status is " + status + ".";
        };
    }
}
