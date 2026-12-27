
package com.tomato.tomato_live.order.tracking;

import com.tomato.tomato_live.auth.entity.User;
import com.tomato.tomato_live.auth.repository.UserRepository;
import com.tomato.tomato_live.order.dto.OrderTrackingUpdate;
import com.tomato.tomato_live.order.entity.Order;
import com.tomato.tomato_live.order.repository.OrderRepository;
import com.tomato.tomato_live.rider.service.RiderLocationService;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.geo.Point;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class OrderTrackingService {

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final RiderLocationService riderLocationService;

    private final ScheduledExecutorService scheduler =
            Executors.newScheduledThreadPool(4);

    public OrderTrackingService(
            OrderRepository orderRepository,
            UserRepository userRepository,
            RiderLocationService riderLocationService) {

        this.orderRepository = orderRepository;
        this.userRepository = userRepository;
        this.riderLocationService = riderLocationService;
    }

    public SseEmitter trackOrder(Long orderId, String customerEmail) {

        User customer = userRepository.findByEmail(customerEmail)
                .orElseThrow(() ->
                        new RuntimeException("Customer not found"));

        // Verify that this order belongs to the customer.
        orderRepository.findByIdAndCustomer_Id(
                orderId, customer.getId()
        ).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        SseEmitter emitter = new SseEmitter(0L);

        Runnable trackingTask = () -> {
            try {
                OrderTrackingUpdate update =
                        getTrackingUpdate(orderId, customer.getId());

                emitter.send(
                        SseEmitter.event()
                                .name("tracking")
                                .data(update, MediaType.APPLICATION_JSON)
                );

            } catch (IOException e) {
                emitter.completeWithError(e);
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
        };

        var scheduledTask = scheduler.scheduleAtFixedRate(
                trackingTask,
                0,
                5,
                TimeUnit.SECONDS
        );

        emitter.onCompletion(() -> scheduledTask.cancel(true));
        emitter.onTimeout(() -> scheduledTask.cancel(true));
        emitter.onError(error -> scheduledTask.cancel(true));

        return emitter;
    }

    @Transactional(readOnly = true)
    public OrderTrackingUpdate getTrackingUpdate(
            Long orderId, Long customerId) {

        Order order = orderRepository
                .findByIdAndCustomer_Id(orderId, customerId)
                .orElseThrow(() ->
                        new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        Double riderLatitude = null;
        Double riderLongitude = null;
        Integer etaMinutes = null;

        if (order.getAssignedRider() != null) {

            Long riderUserId = order.getAssignedRider()
                    .getUser()
                    .getId();

            Point point =
                    riderLocationService.getRiderLocation(riderUserId);

            if (point != null) {

                // Redis GEO: X = longitude, Y = latitude
                riderLongitude = point.getX();
                riderLatitude = point.getY();

                if (order.getDeliveryLatitude() != null
                        && order.getDeliveryLongitude() != null) {

                    double distanceKm = calculateDistance(
                            riderLatitude,
                            riderLongitude,
                            order.getDeliveryLatitude(),
                            order.getDeliveryLongitude()
                    );

                    // Estimated speed: 20 km/hour
                    etaMinutes = (int) Math.ceil(
                            (distanceKm / 20.0) * 60.0
                    );
                }
            }
        }

        return new OrderTrackingUpdate(
                order.getId(),
                order.getStatus().toString(),
                riderLatitude,
                riderLongitude,
                etaMinutes
        );
    }

    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2) {

        final double earthRadiusKm = 6371.0;

        double latDistance = Math.toRadians(lat2 - lat1);
        double lonDistance = Math.toRadians(lon2 - lon1);

        double a =
                Math.sin(latDistance / 2) * Math.sin(latDistance / 2)
                        + Math.cos(Math.toRadians(lat1))
                        * Math.cos(Math.toRadians(lat2))
                        * Math.sin(lonDistance / 2)
                        * Math.sin(lonDistance / 2);

        double c = 2 * Math.atan2(
                Math.sqrt(a),
                Math.sqrt(1 - a)
        );

        return earthRadiusKm * c;
    }
}
