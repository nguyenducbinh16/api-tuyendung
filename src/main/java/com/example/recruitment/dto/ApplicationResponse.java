package com.example.recruitment.dto;

import java.time.Instant;

public record ApplicationResponse(
        Long id,
        Long jobId,
        String fullName,
        String email,
        String cvUrl,
        Instant appliedAt
) {
}
