
package com.tomato.tomato_live.rider.controller;

import com.tomato.tomato_live.rider.dto.RiderAvailabilityRequest;
import com.tomato.tomato_live.rider.dto.RiderProfileRequest;
import com.tomato.tomato_live.rider.dto.RiderProfileResponse;
import com.tomato.tomato_live.rider.service.RiderProfileService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/riders/profile")
public class RiderProfileController {

    private final RiderProfileService riderProfileService;

    public RiderProfileController(
            RiderProfileService riderProfileService) {
        this.riderProfileService = riderProfileService;
    }

    @PostMapping
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderProfileResponse> createProfile(
            @Valid @RequestBody RiderProfileRequest request,
            Authentication authentication) {

        RiderProfileResponse response =
                riderProfileService.createProfile(
                        authentication.getName(),
                        request
                );




        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }


    @GetMapping
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderProfileResponse> getMyProfile(
            Authentication authentication) {

        RiderProfileResponse response =
                riderProfileService.getMyProfile(
                        authentication.getName()
                );

        return ResponseEntity.ok(response);
    }


    @PatchMapping("/availability")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<RiderProfileResponse> updateAvailability(
            @Valid @RequestBody RiderAvailabilityRequest request,
            Authentication authentication) {

        RiderProfileResponse response =
                riderProfileService.updateAvailability(
                        authentication.getName(),
                        request.available()
                );

        return ResponseEntity.ok(response);
    }


}
