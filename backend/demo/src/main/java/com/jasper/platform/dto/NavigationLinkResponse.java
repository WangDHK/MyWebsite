package com.jasper.platform.dto;

import com.jasper.platform.entity.PublishStatus;

public record NavigationLinkResponse(
        Long id,
        String name,
        String description,
        String url,
        String icon,
        Long categoryId,
        Integer sort,
        PublishStatus status
) {
}
