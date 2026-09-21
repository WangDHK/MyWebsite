package com.jasper.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record NoteWriteRequest(
        @NotBlank @Size(max = 128) String title,
        @Size(max = 1024) String summary,
        @NotBlank
        @Size(max = 128)
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "slug must be lowercase kebab-case")
        String slug,
        @Size(max = 50000) String body,
        @NotNull Integer sort
) {
}
