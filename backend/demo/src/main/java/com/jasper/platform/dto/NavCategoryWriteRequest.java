package com.jasper.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NavCategoryWriteRequest(
        @NotBlank @Size(max = 64) String name,
        @NotNull Integer sort
) {
}
