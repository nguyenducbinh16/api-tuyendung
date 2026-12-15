package com.example.recruitment.dto;

import com.example.recruitment.entity.JobStatus;

public record JobFilter(
        String keyword,
        String location,
        JobStatus status
) {
}
