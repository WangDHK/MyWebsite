package com.jasper.platform.dto;

public record LoginResponse(
        String token,
        String tokenType,
        long expiresInSeconds,
        String username
) {
}
