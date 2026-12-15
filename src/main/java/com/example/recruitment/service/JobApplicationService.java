package com.example.recruitment.service;

import com.example.recruitment.dto.ApplicationCreateRequest;
import com.example.recruitment.dto.ApplicationResponse;
import com.example.recruitment.entity.Job;
import com.example.recruitment.entity.JobApplication;
import com.example.recruitment.entity.JobStatus;
import com.example.recruitment.exception.ApiException;
import com.example.recruitment.repository.JobApplicationRepository;
import com.example.recruitment.repository.JobRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class JobApplicationService {

    private static final String DUPLICATE_EMAIL_CONSTRAINT = "uk_applications_job_email";

    private final JobRepository jobRepository;
    private final JobApplicationRepository applicationRepository;

    public JobApplicationService(JobRepository jobRepository,
                                 JobApplicationRepository applicationRepository) {
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
    }

    @Transactional
    public ApplicationResponse apply(Long jobId, ApplicationCreateRequest request) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                        "Job not found with id " + jobId));

        if (job.getStatus() == JobStatus.CLOSED) {
            throw new ApiException(HttpStatus.CONFLICT, "JOB_CLOSED",
                    "Job " + jobId + " is closed and no longer accepts applications");
        }

        String email = normalizeEmail(request.email());
        if (applicationRepository.existsByJobIdAndEmailIgnoreCase(jobId, email)) {
            throw duplicateEmail(email);
        }

        JobApplication application = new JobApplication(
                job,
                request.fullName().trim(),
                email,
                request.cvUrl().trim()
        );

        try {
            applicationRepository.saveAndFlush(application);
        } catch (DataIntegrityViolationException exception) {
            // A concurrent request may insert the same (job_id, email) after the check above.
            if (isDuplicateEmailViolation(exception)) {
                throw duplicateEmail(email);
            }
            throw exception;
        }

        return toResponse(application);
    }

    private ApiException duplicateEmail(String email) {
        return new ApiException(HttpStatus.CONFLICT, "DUPLICATE_APPLICATION",
                "An application with email '" + email + "' already exists for this job");
    }

    private boolean isDuplicateEmailViolation(DataIntegrityViolationException exception) {
        String message = exception.getMostSpecificCause().getMessage();
        return message != null && message.toLowerCase(Locale.ROOT).contains(DUPLICATE_EMAIL_CONSTRAINT);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private ApplicationResponse toResponse(JobApplication application) {
        return new ApplicationResponse(
                application.getId(),
                application.getJob().getId(),
                application.getFullName(),
                application.getEmail(),
                application.getCvUrl(),
                application.getAppliedAt()
        );
    }
}
