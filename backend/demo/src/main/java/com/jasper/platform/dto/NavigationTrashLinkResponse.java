package com.jasper.platform.dto;

import com.jasper.platform.entity.PublishStatus;

public record NavigationTrashLinkResponse(
        Long id,
        String name,
        String description,
        String url,
        String icon,
        Long categoryId,
        String categoryName,
        PublishStatus categoryStatus,
        Integer sort,
        PublishStatus status
) {
}
