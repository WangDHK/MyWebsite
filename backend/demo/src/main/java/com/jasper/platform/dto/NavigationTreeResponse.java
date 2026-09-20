package com.jasper.platform.dto;

import java.util.List;

public record NavigationTreeResponse(
        List<NavigationCategoryResponse> categories
) {
}
