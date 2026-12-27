
package com.tomato.tomato_live.rider.controller;

import com.tomato.tomato_live.auth.repository.UserRepository;
import com.tomato.tomato_live.dispatch.dto.DispatchOfferResponse;
import com.tomato.tomato_live.dispatch.service.DispatchOfferService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/riders")
public class RiderOfferAcceptanceController {

    private final UserRepository userRepository;
    private final DispatchOfferService dispatchOfferService;

    public RiderOfferAcceptanceController(
            UserRepository userRepository,
            DispatchOfferService dispatchOfferService) {

        this.userRepository = userRepository;
        this.dispatchOfferService = dispatchOfferService;
    }

    @PostMapping("/{id}/offers/{offerId}/accept")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<DispatchOfferResponse> acceptOffer(
            @PathVariable Long id,
            @PathVariable Long offerId,
            Authentication authentication) {

        var rider = userRepository.findByEmail(authentication.getName())
                .orElseThrow();

        if (!rider.getId().equals(id)) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.FORBIDDEN,
                    "You cannot accept offers for another rider"
            );
        }

        DispatchOfferResponse response =
                dispatchOfferService.acceptOffer(
                        rider.getId(),
                        offerId
                );

        return ResponseEntity.ok(response);
    }
}
