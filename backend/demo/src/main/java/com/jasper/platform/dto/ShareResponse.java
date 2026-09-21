package com.jasper.platform.dto;

import com.jasper.platform.entity.PublishStatus;
import java.time.Instant;

public record ShareResponse(
        Long id,
        String title,
        String summary,
        String url,
        String source,
        Integer sort,
        PublishStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
