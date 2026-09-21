package com.jasper.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record AboutWriteRequest(
        @NotBlank @Size(max = 128) String displayName,
        @Size(max = 256) String headline,
        @Size(max = 20000) String bio,
        @Size(max = 512) String githubUrl,
        @Size(max = 256) String email,
        LocalDate workStartDate
) {
}
