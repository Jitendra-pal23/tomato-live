
package com.tomato.tomato_live.rider.service;

import com.tomato.tomato_live.dispatch.service.WaitingOrderDispatchService;
import org.springframework.data.geo.Circle;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;

@Service
public class RiderLocationService {

    private static final String RIDER_GEO_KEY = "riders:locations";

    private static final long OFFLINE_TIMEOUT_SECONDS = 60;

    private static final DefaultRedisScript<Long> ONLINE_STATUS_SCRIPT =
            new DefaultRedisScript<>(
                    """
                    local wasOnline = redis.call('EXISTS', KEYS[1])
                    redis.call('SET', KEYS[1], ARGV[1], 'EX', ARGV[2])
                    if wasOnline == 0 then
                        return 1
                    else
                        return 0
                    end
                    """,
                    Long.class
            );

    private final StringRedisTemplate redisTemplate;
    private final WaitingOrderDispatchService waitingOrderDispatchService;

    public RiderLocationService(
            StringRedisTemplate redisTemplate,
            WaitingOrderDispatchService waitingOrderDispatchService) {
        this.redisTemplate = redisTemplate;
        this.waitingOrderDispatchService = waitingOrderDispatchService;
    }

    public void updateLocation(
            Long riderId,
            Double latitude,
            Double longitude) {

        redisTemplate.opsForGeo().add(
                RIDER_GEO_KEY,
                new Point(longitude, latitude),
                riderId.toString()
        );

        Long becameOnline = redisTemplate.execute(
                ONLINE_STATUS_SCRIPT,
                Collections.singletonList("rider:last_seen:" + riderId),
                Instant.now().toString(),
                String.valueOf(OFFLINE_TIMEOUT_SECONDS)
        );

        if (Long.valueOf(1).equals(becameOnline)) {
            waitingOrderDispatchService.retryWaitingOrders();
        }
    }

    public List<GeoResult<RedisGeoCommands.GeoLocation<String>>> findNearbyRiders(
            Double latitude,
            Double longitude,
            double radiusInMeters) {

        Circle searchArea = new Circle(
                new Point(longitude, latitude),
                new Distance(radiusInMeters)
        );

        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().radius(
                        RIDER_GEO_KEY,
                        searchArea
                );

        if (results == null) {
            return Collections.emptyList();
        }

        return results.getContent();
    }

    public boolean isRiderOnline(Long riderId) {
        return Boolean.TRUE.equals(
                redisTemplate.hasKey("rider:last_seen:" + riderId)
        );
    }

    public Point getRiderLocation(Long riderId) {

        List<Point> points = redisTemplate.opsForGeo()
                .position(RIDER_GEO_KEY, riderId.toString());

        if (points == null || points.isEmpty()) {
            return null;
        }

        return points.get(0);
    }
}
