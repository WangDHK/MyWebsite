package com.jasper.platform.dto;

import com.jasper.platform.entity.PublishStatus;

public record NavCategoryItemResponse(
        Long id,
        String name,
        Integer sort,
        PublishStatus status
) {
}
