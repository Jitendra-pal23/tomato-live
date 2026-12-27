
package com.tomato.tomato_live.rider.service;

import com.tomato.tomato_live.auth.entity.Role;
import com.tomato.tomato_live.auth.entity.User;
import com.tomato.tomato_live.auth.repository.UserRepository;
import com.tomato.tomato_live.rider.dto.RiderProfileRequest;
import com.tomato.tomato_live.rider.dto.RiderProfileResponse;
import com.tomato.tomato_live.rider.entity.RiderProfile;
import com.tomato.tomato_live.rider.repository.RiderProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RiderProfileService {

    private final RiderProfileRepository riderProfileRepository;
    private final UserRepository userRepository;

    public RiderProfileService(
            RiderProfileRepository riderProfileRepository,
            UserRepository userRepository) {
        this.riderProfileRepository = riderProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public RiderProfileResponse createProfile(
            String email,
            RiderProfileRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (user.getRole() != Role.RIDER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only riders can create rider profiles");
        }

        if (riderProfileRepository.existsByUser_Id(user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Rider profile already exists");
        }

        if (riderProfileRepository.existsByVehicleNumber(
                request.vehicleNumber())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Vehicle number is already registered");
        }

        RiderProfile profile = new RiderProfile();

        profile.setUser(user);
        profile.setVehicleType(request.vehicleType());
        profile.setVehicleNumber(request.vehicleNumber());
        profile.setMaxCapacity(request.maxCapacity());
        profile.setCurrentOrders(0);
        profile.setAvailable(true);

        RiderProfile savedProfile =
                riderProfileRepository.save(profile);

        return toResponse(savedProfile);
    }


    @Transactional(readOnly = true)
    public RiderProfileResponse getMyProfile(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (user.getRole() != Role.RIDER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only riders can access rider profiles");
        }

        RiderProfile profile = riderProfileRepository
                .findByUser_Id(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Rider profile not found"));

        return toResponse(profile);
    }


    private RiderProfileResponse toResponse(RiderProfile profile) {
        User user = profile.getUser();

        return new RiderProfileResponse(
                profile.getId(),
                user.getId(),
                user.getName(),
                user.getEmail(),
                profile.getVehicleType(),
                profile.getVehicleNumber(),
                profile.getMaxCapacity(),
                profile.getCurrentOrders(),
                profile.getAvailable()
        );
    }


    @Transactional
    public RiderProfileResponse updateAvailability(
            String email,
            Boolean available) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"));

        if (user.getRole() != Role.RIDER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Only riders can update availability");
        }

        RiderProfile profile = riderProfileRepository
                .findByUser_Id(user.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Rider profile not found"));

        if (!available && profile.getCurrentOrders() > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot go offline while you have active orders");
        }

        profile.setAvailable(available);

        RiderProfile updatedProfile =
                riderProfileRepository.save(profile);

        return toResponse(updatedProfile);
    }

}
