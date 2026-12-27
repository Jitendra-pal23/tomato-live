
package com.tomato.tomato_live.rider.controller;

import com.tomato.tomato_live.auth.repository.UserRepository;
import com.tomato.tomato_live.dispatch.dto.DispatchOfferResponse;
import com.tomato.tomato_live.dispatch.entity.DispatchOffer;
import com.tomato.tomato_live.dispatch.entity.DispatchOfferStatus;
import com.tomato.tomato_live.dispatch.repository.DispatchOfferRepository;
import com.tomato.tomato_live.rider.entity.RiderProfile;
import com.tomato.tomato_live.rider.repository.RiderProfileRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/riders")
public class RiderOfferController {

    private final UserRepository userRepository;
    private final RiderProfileRepository riderProfileRepository;
    private final DispatchOfferRepository dispatchOfferRepository;

    public RiderOfferController(
            UserRepository userRepository,
            RiderProfileRepository riderProfileRepository,
            DispatchOfferRepository dispatchOfferRepository) {

        this.userRepository = userRepository;
        this.riderProfileRepository = riderProfileRepository;
        this.dispatchOfferRepository = dispatchOfferRepository;
    }

    @GetMapping("/{id}/offers")
    @PreAuthorize("hasRole('RIDER')")
    public List<DispatchOfferResponse> getMyOffers(
            @PathVariable Long id,
            Authentication authentication) {

        var rider = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Rider not found"));

        // A rider can only access their own offers.
        if (!rider.getId().equals(id)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot access another rider's offers");
        }

        RiderProfile profile = riderProfileRepository
                .findByUser_Id(rider.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Rider profile not found"));

        List<DispatchOffer> offers =
                dispatchOfferRepository.findOffersWithOrder(
                        profile.getId(),
                        DispatchOfferStatus.PENDING);

        return offers.stream()
                .map(offer -> new DispatchOfferResponse(
                        offer.getId(),
                        offer.getOrder().getId(),
                        offer.getOrder().getRestaurantId(),
                        offer.getOrder().getTotal(),
                        offer.getStatus().name(),
                        offer.getExpiresAt()
                ))
                .toList();
    }
}
