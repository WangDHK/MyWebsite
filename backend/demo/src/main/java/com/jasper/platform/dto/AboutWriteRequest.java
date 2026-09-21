package com.jasper.platform.dto;

import com.jasper.platform.entity.DeskVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record AboutWriteRequest(
        @NotBlank @Size(max = 128) String displayName,
        @Size(max = 256) String headline,
        @Size(max = 20000) String bio,
        @Size(max = 512) String githubUrl,
        @Size(max = 256) String email,
        @NotNull DeskVisibility deskVisibility,
        LocalDate workStartDate
) {
}
