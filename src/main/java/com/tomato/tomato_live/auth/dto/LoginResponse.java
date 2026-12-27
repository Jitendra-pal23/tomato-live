package com.tomato.tomato_live.auth.dto;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresIn
) {}