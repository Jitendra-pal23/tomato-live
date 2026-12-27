package com.tomato.tomato_live.eval.service;

import com.tomato.tomato_live.auth.entity.Role;
import com.tomato.tomato_live.auth.entity.User;
import com.tomato.tomato_live.auth.repository.UserRepository;
import com.tomato.tomato_live.auth.security.JwtService;
import com.tomato.tomato_live.eval.dto.EvalActorsRequest;
import com.tomato.tomato_live.eval.dto.EvalActorsResponse;
import com.tomato.tomato_live.rider.entity.RiderProfile;
import com.tomato.tomato_live.rider.repository.RiderProfileRepository;
import com.tomato.tomato_live.rider.service.RiderLocationService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class EvalService {

    private final UserRepository userRepository;
    private final RiderProfileRepository riderProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RiderLocationService riderLocationService;

    public EvalService(
            UserRepository userRepository,
            RiderProfileRepository riderProfileRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RiderLocationService riderLocationService) {

        this.userRepository = userRepository;
        this.riderProfileRepository = riderProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.riderLocationService = riderLocationService;
    }

    @Transactional
    public EvalActorsResponse createActors(EvalActorsRequest request) {

        List<EvalActorsResponse.RiderActor> riders = new ArrayList<>();
        List<EvalActorsResponse.Actor> restaurants = new ArrayList<>();
        List<EvalActorsResponse.Actor> customers = new ArrayList<>();

        // Create riders
        for (int i = 0; i < request.riders(); i++) {

            User rider = createUser("Rider", Role.RIDER);

            RiderProfile profile = new RiderProfile();
            profile.setUser(rider);
            profile.setVehicleType("BIKE");
            profile.setVehicleNumber(
                    "EVAL-" + UUID.randomUUID()
                            .toString().substring(0, 8).toUpperCase()
            );
            profile.setMaxCapacity(request.rider_capacity());
            profile.setCurrentOrders(0);
            profile.setAvailable(true);

            RiderProfile savedProfile =
                    riderProfileRepository.save(profile);

            // Initialize rider location in Redis
            riderLocationService.updateLocation(
                    rider.getId(),
                    request.near().lat(),
                    request.near().lng()
            );

            String token = jwtService.generateToken(
                    rider.getEmail(),
                    rider.getRole().name()
            );

            riders.add(new EvalActorsResponse.RiderActor(
                    rider.getId(),
                    savedProfile.getId(),
                    rider.getEmail(),
                    token,
                    savedProfile.getMaxCapacity()
            ));
        }

        // Create restaurants
        for (int i = 0; i < request.restaurants(); i++) {

            User restaurant = createUser("Restaurant", Role.RESTAURANT);

            restaurants.add(new EvalActorsResponse.Actor(
                    restaurant.getId(),
                    restaurant.getEmail(),
                    jwtService.generateToken(
                            restaurant.getEmail(),
                            restaurant.getRole().name()
                    )
            ));
        }

        // Create customers
        for (int i = 0; i < request.customers(); i++) {

            User customer = createUser("Customer", Role.CUSTOMER);

            customers.add(new EvalActorsResponse.Actor(
                    customer.getId(),
                    customer.getEmail(),
                    jwtService.generateToken(
                            customer.getEmail(),
                            customer.getRole().name()
                    )
            ));
        }

        return new EvalActorsResponse(
                riders,
                restaurants,
                customers
        );
    }

    private User createUser(String prefix, Role role) {

        String uniqueId = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        User user = new User();
        user.setName(prefix + " " + uniqueId);
        user.setEmail(
                prefix.toLowerCase() + "." + uniqueId + "@eval.tomato.local"
        );
        user.setPasswordHash(
                passwordEncoder.encode(UUID.randomUUID().toString())
        );
        user.setRole(role);
        user.setEnabled(true);

        return userRepository.save(user);
    }
}