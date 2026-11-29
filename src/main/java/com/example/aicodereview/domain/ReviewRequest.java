package com.example.aicodereview.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReviewRequest(
        @NotBlank @Size(max = 40000) String code,
        @Size(max = 80) String language,
        @Size(max = 160) String focus
) {
}
