package com.jasper.platform.dto;

import com.jasper.platform.entity.DemoItemStatus;
import java.time.Instant;

public record DemoItemResponse(
        Long id,
        String name,
        String description,
        DemoItemStatus status,
        Integer sort,
        Instant createdAt,
        Instant updatedAt
) {
}
