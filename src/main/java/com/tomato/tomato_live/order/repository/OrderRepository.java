
package com.tomato.tomato_live.order.repository;

import com.tomato.tomato_live.order.entity.Order;
import com.tomato.tomato_live.order.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByCustomer_IdAndIdempotencyKey(
            Long customerId,
            String idempotencyKey
    );

    // Tracking reads the rider outside a transaction, so load it up front.
    @EntityGraph(attributePaths = {"assignedRider", "assignedRider.user"})
    Optional<Order> findByIdAndCustomer_Id(
            Long id,
            Long customerId
    );

    Optional<Order> findByIdAndRestaurantId(
            Long id,
            Long restaurantId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :orderId")
    Optional<Order> findByIdWithLock(
            @Param("orderId") Long orderId
    );

    List<Order> findByStatusAndAssignedRiderIsNullAndPickupLatitudeIsNotNullAndPickupLongitudeIsNotNull(
            OrderStatus status
    );
}
