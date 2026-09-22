package com.jasper.platform.dto;

import com.jasper.platform.entity.PublishStatus;
import java.time.Instant;

public record BookmarkResponse(
        Long id,
        String title,
        String summary,
        String url,
        String category,
        Integer sort,
        PublishStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
