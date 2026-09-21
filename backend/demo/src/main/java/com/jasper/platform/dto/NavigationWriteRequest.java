package com.jasper.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NavigationWriteRequest(
        @NotBlank @Size(max = 128) String name,
        @Size(max = 512) String description,
        @NotBlank @Size(max = 512) String url,
        @Size(max = 512) String icon,
        @NotNull Long categoryId,
        @NotNull Integer sort
) {
}
