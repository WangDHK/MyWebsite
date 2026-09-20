package com.jasper.platform.dto;

import com.jasper.platform.entity.PublishStatus;
import java.util.List;

public record NavigationCategoryResponse(
        Long id,
        String name,
        Integer sort,
        PublishStatus status,
        List<NavigationLinkResponse> links
) {
}
