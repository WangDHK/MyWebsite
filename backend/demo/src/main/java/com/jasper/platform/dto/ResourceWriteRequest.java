package com.jasper.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResourceWriteRequest(
        @NotBlank @Size(max = 128) String title,
        @Size(max = 1024) String summary,
        @Size(max = 512) String url,
        @Size(max = 64) String category,
        @NotNull Integer sort
) {
}
