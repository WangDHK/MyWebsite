package com.jasper.platform.dto;

import com.jasper.platform.entity.PublishStatus;
import java.time.Instant;

public record ProjectResponse(
        Long id,
        String title,
        String summary,
        String url,
        String repoUrl,
        String coverUrl,
        Integer sort,
        PublishStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
