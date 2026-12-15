package com.example.recruitment.dto;

import java.time.Instant;

public record CompanyResponse(
        Long id,
        String name,
        String address,
        String website,
        Instant createdAt,
        Instant updatedAt
) {
}
