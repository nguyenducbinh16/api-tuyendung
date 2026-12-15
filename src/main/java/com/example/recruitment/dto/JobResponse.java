package com.example.recruitment.dto;

import com.example.recruitment.entity.JobStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record JobResponse(
        Long id,
        String title,
        String description,
        BigDecimal salaryFrom,
        BigDecimal salaryTo,
        String location,
        JobStatus status,
        Long companyId,
        String companyName,
        Instant createdAt,
        Instant updatedAt
) {
}
