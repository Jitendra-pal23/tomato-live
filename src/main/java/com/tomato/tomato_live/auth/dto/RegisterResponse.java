package com.tomato.tomato_live.auth.dto;

public record RegisterResponse(
        Long id,
        String name,
        String email,
        String role
) {}