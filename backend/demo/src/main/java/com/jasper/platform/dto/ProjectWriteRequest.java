package com.jasper.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProjectWriteRequest(
        @NotBlank @Size(max = 128) String title,
        @Size(max = 1024) String summary,
        @Size(max = 512) String url,
        @Size(max = 512) String repoUrl,
        @Size(max = 512) String coverUrl,
        @NotNull Integer sort
) {
}
