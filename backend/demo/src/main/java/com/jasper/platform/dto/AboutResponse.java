package com.jasper.platform.dto;

import com.jasper.platform.entity.DeskVisibility;
import java.time.Instant;
import java.time.LocalDate;

public record AboutResponse(
        Long id,
        String displayName,
        String headline,
        String bio,
        String githubUrl,
        String email,
        DeskVisibility deskVisibility,
        LocalDate workStartDate,
        Instant createdAt,
        Instant updatedAt
) {
}
