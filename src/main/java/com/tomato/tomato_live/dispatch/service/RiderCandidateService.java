
package com.tomato.tomato_live.dispatch.service;

import com.tomato.tomato_live.dispatch.dto.RiderDispatchCandidate;
import com.tomato.tomato_live.rider.entity.RiderProfile;
import com.tomato.tomato_live.rider.repository.RiderProfileRepository;
import com.tomato.tomato_live.rider.service.RiderLocationService;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class RiderCandidateService {

    private final RiderProfileRepository riderProfileRepository;
    private final RiderLocationService riderLocationService;

    public RiderCandidateService(
            RiderProfileRepository riderProfileRepository,
            RiderLocationService riderLocationService) {
        this.riderProfileRepository = riderProfileRepository;
        this.riderLocationService = riderLocationService;
    }

    public List<RiderDispatchCandidate> findEligibleRiders(
            Double latitude,
            Double longitude,
            double radiusInMeters) {

        List<GeoResult<RedisGeoCommands.GeoLocation<String>>> nearbyRiders =
                riderLocationService.findNearbyRiders(
                        latitude,
                        longitude,
                        radiusInMeters
                );

        List<RiderProfile> availableProfiles =
                riderProfileRepository.findByAvailableTrue();

        List<RiderDispatchCandidate> candidates = new ArrayList<>();

        System.out.println("Nearby riders count: " + nearbyRiders.size());
        System.out.println("Available profiles count: " + availableProfiles.size());

        for (GeoResult<RedisGeoCommands.GeoLocation<String>> result : nearbyRiders) {

            Long riderUserId = Long.valueOf(
                    result.getContent().getName()
            );

            System.out.println("Checking rider user ID: " + riderUserId);
            System.out.println("Online: " + riderLocationService.isRiderOnline(riderUserId));
            System.out.println("Location: " + riderLocationService.getRiderLocation(riderUserId));

            RiderProfile profile = availableProfiles.stream()
                    .filter(r -> r.getUser().getId().equals(riderUserId))
                    .filter(r -> r.getCurrentOrders() < r.getMaxCapacity())
                    .findFirst()
                    .orElse(null);

            System.out.println("Profile found: " + (profile != null));

            if (profile == null ||
                    !riderLocationService.isRiderOnline(riderUserId)) {
                continue;
            }

            Point riderLocation =
                    riderLocationService.getRiderLocation(riderUserId);

            if (riderLocation == null) {
                continue;
            }

            double distanceInMeters = result.getDistance().getValue();

            candidates.add(new RiderDispatchCandidate(
                    profile.getId(),
                    riderUserId,
                    riderLocation.getY(),
                    riderLocation.getX(),
                    distanceInMeters
            ));
        }

        candidates.sort(
                Comparator.comparingDouble(
                        RiderDispatchCandidate::distanceInMeters
                )
        );

        System.out.println("Final eligible candidates: " + candidates.size());

        return candidates;
    }
}
