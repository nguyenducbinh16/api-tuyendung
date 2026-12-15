package com.example.recruitment.controller;

import com.example.recruitment.dto.JobFilter;
import com.example.recruitment.dto.JobRequest;
import com.example.recruitment.dto.JobResponse;
import com.example.recruitment.dto.PageResponse;
import com.example.recruitment.entity.JobStatus;
import com.example.recruitment.service.JobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/jobs")
@Tag(name = "Jobs", description = "Create, search, update and delete job postings")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    @Operation(summary = "Search jobs with filters, paging and sorting",
            description = "keyword matches title, description and company name; location matches partially, "
                    + "case-insensitively. sort format: field,asc|desc. Page numbers start at 0.")
    public PageResponse<JobResponse> search(
            @Parameter(description = "Keyword to match against title, description and company name")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "Partial, case-insensitive location filter")
            @RequestParam(required = false) String location,
            @Parameter(description = "OPEN or CLOSED")
            @RequestParam(required = false) JobStatus status,
            @Parameter(description = "Zero-based page index")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size, from 1 to 100")
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "field,asc|desc; allowed fields: id, title, salaryFrom, salaryTo, location, status, createdAt, updatedAt")
            @RequestParam(defaultValue = "createdAt,desc") String sort
    ) {
        return jobService.search(new JobFilter(keyword, location, status), page, size, sort);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a job by id")
    public JobResponse findById(@PathVariable Long id) {
        return jobService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a job")
    public JobResponse create(@Valid @RequestBody JobRequest request) {
        return jobService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Replace a job")
    public JobResponse update(@PathVariable Long id, @Valid @RequestBody JobRequest request) {
        return jobService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a job", description = "Fails with 409 when the job still has applications")
    public void delete(@PathVariable Long id) {
        jobService.delete(id);
    }
}
