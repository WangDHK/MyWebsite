package com.jasper.platform.dto;

import com.jasper.platform.entity.PublishStatus;
import java.time.Instant;

public record NoteResponse(
        Long id,
        String title,
        String summary,
        String slug,
        String body,
        Integer sort,
        PublishStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
