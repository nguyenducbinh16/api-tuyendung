package com.example.recruitment.controller;

import com.example.recruitment.dto.ApplicationCreateRequest;
import com.example.recruitment.dto.ApplicationResponse;
import com.example.recruitment.service.JobApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/jobs/{jobId}/applications")
@Tag(name = "Applications", description = "Submit applications to a job")
public class JobApplicationController {

    private final JobApplicationService jobApplicationService;

    public JobApplicationController(JobApplicationService jobApplicationService) {
        this.jobApplicationService = jobApplicationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Apply to a job",
            description = "Rejects duplicate emails (case-insensitive) for the same job and applications to CLOSED jobs")
    public ApplicationResponse apply(@PathVariable Long jobId,
                                     @Valid @RequestBody ApplicationCreateRequest request) {
        return jobApplicationService.apply(jobId, request);
    }
}
