package com.example.recruitment.dto;

import com.example.recruitment.entity.JobStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record JobRequest(
        @NotBlank(message = "title is required")
        @Size(max = 200, message = "title must be at most 200 characters")
        String title,

        @NotBlank(message = "description is required")
        @Size(max = 5000, message = "description must be at most 5000 characters")
        String description,

        @NotNull(message = "salaryFrom is required")
        @DecimalMin(value = "0", message = "salaryFrom must be greater than or equal to 0")
        @Digits(integer = 13, fraction = 2, message = "salaryFrom must have at most 13 integer digits and 2 decimal places")
        BigDecimal salaryFrom,

        @NotNull(message = "salaryTo is required")
        @DecimalMin(value = "0", message = "salaryTo must be greater than or equal to 0")
        @Digits(integer = 13, fraction = 2, message = "salaryTo must have at most 13 integer digits and 2 decimal places")
        BigDecimal salaryTo,

        @NotBlank(message = "location is required")
        @Size(max = 150, message = "location must be at most 150 characters")
        String location,

        @NotNull(message = "status is required")
        JobStatus status,

        @NotNull(message = "companyId is required")
        @Positive(message = "companyId must be greater than 0")
        Long companyId
) {
}
