
package com.tomato.tomato_live.dispatch.service;

import com.tomato.tomato_live.dispatch.dto.DispatchOfferResponse;
import com.tomato.tomato_live.dispatch.dto.RiderDispatchCandidate;
import com.tomato.tomato_live.dispatch.entity.DispatchOffer;
import com.tomato.tomato_live.dispatch.entity.DispatchOfferStatus;
import com.tomato.tomato_live.dispatch.repository.DispatchOfferRepository;
import com.tomato.tomato_live.order.entity.Order;
import com.tomato.tomato_live.order.entity.OrderStatus;
import com.tomato.tomato_live.order.repository.OrderRepository;
import com.tomato.tomato_live.rider.entity.RiderProfile;
import com.tomato.tomato_live.rider.repository.RiderProfileRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class DispatchOfferService {

    private static final double SEARCH_RADIUS_METERS = 5000;
    private static final long OFFER_EXPIRY_SECONDS = 30;

    private final DispatchOfferRepository dispatchOfferRepository;
    private final OrderRepository orderRepository;
    private final RiderProfileRepository riderProfileRepository;
    private final RiderCandidateService riderCandidateService;

    public DispatchOfferService(
            DispatchOfferRepository dispatchOfferRepository,
            OrderRepository orderRepository,
            RiderProfileRepository riderProfileRepository,
            RiderCandidateService riderCandidateService) {

        this.dispatchOfferRepository = dispatchOfferRepository;
        this.orderRepository = orderRepository;
        this.riderProfileRepository = riderProfileRepository;
        this.riderCandidateService = riderCandidateService;
    }

    @Transactional
    public DispatchOfferResponse createOfferForOrder(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        if (order.getStatus() != OrderStatus.READY) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only READY orders can be dispatched"
            );
        }

        List<DispatchOffer> previousOffers =
                dispatchOfferRepository.findByOrder_Id(orderId);

        LocalDateTime now = LocalDateTime.now();

        for (DispatchOffer offer : previousOffers) {

            if (offer.getStatus() == DispatchOfferStatus.ACCEPTED) {
                return toResponse(offer);
            }

            if (offer.getStatus() == DispatchOfferStatus.PENDING) {

                if (offer.getExpiresAt().isAfter(now)) {
                    return toResponse(offer);
                }

                offer.setStatus(DispatchOfferStatus.EXPIRED);
                offer.setRespondedAt(now);
                dispatchOfferRepository.save(offer);
            }
        }

        if (order.getPickupLatitude() == null ||
                order.getPickupLongitude() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Order pickup coordinates are missing"
            );
        }

        List<RiderDispatchCandidate> candidates =
                riderCandidateService.findEligibleRiders(
                        order.getPickupLatitude(),
                        order.getPickupLongitude(),
                        SEARCH_RADIUS_METERS
                );

        Set<Long> previouslyOfferedRiders = new HashSet<>();

        for (DispatchOffer offer : previousOffers) {
            previouslyOfferedRiders.add(
                    offer.getRiderProfile().getId()
            );
        }

        for (RiderDispatchCandidate candidate : candidates) {

            if (previouslyOfferedRiders.contains(
                    candidate.riderProfileId())) {
                continue;
            }

            RiderProfile riderProfile =
                    riderProfileRepository.findById(
                            candidate.riderProfileId()
                    ).orElse(null);

            if (riderProfile == null) {
                continue;
            }

            DispatchOffer newOffer = new DispatchOffer();
            newOffer.setOrder(order);
            newOffer.setRiderProfile(riderProfile);
            newOffer.setStatus(DispatchOfferStatus.PENDING);
            newOffer.setExpiresAt(
                    now.plusSeconds(OFFER_EXPIRY_SECONDS)
            );

            DispatchOffer savedOffer =
                    dispatchOfferRepository.save(newOffer);

            return toResponse(savedOffer);
        }

        throw new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "No eligible riders available for this order"
        );
    }

    @Transactional
    public DispatchOfferResponse acceptOffer(
            Long riderUserId,
            Long offerId) {

        DispatchOffer offer = dispatchOfferRepository.findById(offerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Offer not found"
                ));

        Long orderId = offer.getOrder().getId();

        // Lock the order to prevent two riders accepting it simultaneously.
        Order order = orderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        Long profileId = offer.getRiderProfile().getId();

        // Lock the rider profile to protect rider capacity.
        RiderProfile rider = riderProfileRepository
                .findByIdWithLock(profileId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Rider profile not found"
                ));

        if (!rider.getUser().getId().equals(riderUserId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot accept another rider's offer"
            );
        }

        if (offer.getStatus() != DispatchOfferStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This offer is no longer pending"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        if (!offer.getExpiresAt().isAfter(now)) {
            throw new ResponseStatusException(
                    HttpStatus.GONE,
                    "This offer has expired"
            );
        }

        if (order.getStatus() != OrderStatus.READY) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This order is no longer ready for dispatch"
            );
        }

        if (order.getAssignedRider() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This order has already been assigned"
            );
        }

        boolean alreadyAccepted =
                dispatchOfferRepository.existsByOrder_IdAndStatus(
                        orderId,
                        DispatchOfferStatus.ACCEPTED
                );

        if (alreadyAccepted) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Another rider has already accepted this order"
            );
        }

        if (!Boolean.TRUE.equals(rider.getAvailable())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Rider is not available"
            );
        }

        if (rider.getCurrentOrders() >= rider.getMaxCapacity()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Rider has reached maximum order capacity"
            );
        }

        // Assign this rider to the order.
        order.setAssignedRider(rider);

        // Increase the rider's active order count.
        rider.setCurrentOrders(rider.getCurrentOrders() + 1);

        // Mark the offer as accepted.
        offer.setStatus(DispatchOfferStatus.ACCEPTED);
        offer.setRespondedAt(now);

        orderRepository.save(order);
        riderProfileRepository.save(rider);
        dispatchOfferRepository.save(offer);

        return toResponse(offer);
    }

    private DispatchOfferResponse toResponse(DispatchOffer offer) {

        return new DispatchOfferResponse(
                offer.getId(),
                offer.getOrder().getId(),
                offer.getOrder().getRestaurantId(),
                offer.getOrder().getTotal(),
                offer.getStatus().name(),
                offer.getExpiresAt()
        );
    }
}
