
package com.tomato.tomato_live.dispatch.repository;

import com.tomato.tomato_live.dispatch.entity.DispatchOffer;
import com.tomato.tomato_live.dispatch.entity.DispatchOfferStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface DispatchOfferRepository
        extends JpaRepository<DispatchOffer, Long> {

    List<DispatchOffer> findByOrder_Id(Long orderId);

    @Query("""
        SELECT o
        FROM DispatchOffer o
        JOIN FETCH o.order
        WHERE o.riderProfile.id = :riderProfileId
        AND o.status = :status
        """)
    List<DispatchOffer> findOffersWithOrder(
            @Param("riderProfileId") Long riderProfileId,
            @Param("status") DispatchOfferStatus status
    );

    Optional<DispatchOffer> findByIdAndRiderProfile_Id(
            Long offerId,
            Long riderProfileId
    );

    boolean existsByOrder_IdAndStatus(
            Long orderId,
            DispatchOfferStatus status
    );

    Optional<DispatchOffer>
    findFirstByOrder_IdAndStatusOrderByCreatedAtDesc(
            Long orderId,
            DispatchOfferStatus status
    );

    List<DispatchOffer> findByStatusAndExpiresAtLessThanEqual(
            DispatchOfferStatus status,
            LocalDateTime expiresAt
    );
}
