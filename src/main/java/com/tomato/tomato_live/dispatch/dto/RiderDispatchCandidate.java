package com.tomato.tomato_live.dispatch.dto;

public record RiderDispatchCandidate(
        Long riderProfileId,
        Long riderUserId,
        Double latitude,
        Double longitude,
        Double distanceInMeters
) {}