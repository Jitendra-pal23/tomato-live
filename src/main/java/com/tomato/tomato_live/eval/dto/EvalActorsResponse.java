package com.tomato.tomato_live.eval.dto;

import java.util.List;

public record EvalActorsResponse(
        List<RiderActor> riders,
        List<Actor> restaurants,
        List<Actor> customers
) {
    public record RiderActor(
            Long userId,
            Long riderProfileId,
            String email,
            String token,
            Integer capacity
    ) {}

    public record Actor(
            Long userId,
            String email,
            String token
    ) {}
}