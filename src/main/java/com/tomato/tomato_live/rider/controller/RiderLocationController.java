
package com.tomato.tomato_live.rider.controller;

import com.tomato.tomato_live.auth.entity.Role;
import com.tomato.tomato_live.auth.repository.UserRepository;
import com.tomato.tomato_live.rider.dto.RiderLocationRequest;
import com.tomato.tomato_live.rider.service.RiderLocationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/riders")
public class RiderLocationController {

    private final RiderLocationService riderLocationService;
    private final UserRepository userRepository;

    public RiderLocationController(
            RiderLocationService riderLocationService,
            UserRepository userRepository) {
        this.riderLocationService = riderLocationService;
        this.userRepository = userRepository;
    }

    @PostMapping("/location")
    @PreAuthorize("hasRole('RIDER')")
    public ResponseEntity<Void> updateLocation(
            @Valid @RequestBody RiderLocationRequest request,
            Authentication authentication) {

        var rider = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalArgumentException("Rider not found")
                );

        if (rider.getRole() != Role.RIDER) {
            throw new IllegalArgumentException("Invalid rider account");
        }

        riderLocationService.updateLocation(
                rider.getId(),
                request.latitude(),
                request.longitude()
        );

        return ResponseEntity.noContent().build();
    }
}
