package com.jasper.platform.dto;

import java.time.Instant;

public record AboutResponse(
        Long id,
        String displayName,
        String headline,
        String bio,
        String githubUrl,
        String email,
        Instant createdAt,
        Instant updatedAt
) {
}
