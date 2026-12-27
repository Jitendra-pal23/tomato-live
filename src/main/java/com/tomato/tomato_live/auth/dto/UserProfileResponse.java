package com.tomato.tomato_live.auth.dto;

public record UserProfileResponse(
        Long id,
        String name,
        String email,
        String role
) {}