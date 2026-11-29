package com.example.aicodereview.domain;

import java.time.Instant;
import java.util.List;

public record ReviewResponse(
        String summary,
        List<Finding> findings,
        String model,
        Instant reviewedAt
) {
    public record Finding(
            String severity,
            String category,
            String title,
            String description,
            Integer line,
            String suggestion,
            String code
    ) {
    }
}
