package com.example.recruitment.service;

import com.example.recruitment.dto.ApplicationCreateRequest;
import com.example.recruitment.dto.ApplicationResponse;
import com.example.recruitment.entity.Company;
import com.example.recruitment.entity.Job;
import com.example.recruitment.entity.JobApplication;
import com.example.recruitment.entity.JobStatus;
import com.example.recruitment.exception.ApiException;
import com.example.recruitment.repository.JobApplicationRepository;
import com.example.recruitment.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobApplicationServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private JobApplicationRepository applicationRepository;

    @InjectMocks
    private JobApplicationService jobApplicationService;

    @Test
    void apply_trimsNamesNormalizesEmailAndStoresApplication() {
        Job job = job(5L, JobStatus.OPEN);
        when(jobRepository.findById(5L)).thenReturn(Optional.of(job));
        when(applicationRepository.existsByJobIdAndEmailIgnoreCase(5L, "user@example.com")).thenReturn(false);
        when(applicationRepository.saveAndFlush(any(JobApplication.class))).thenAnswer(invocation -> {
            JobApplication application = invocation.getArgument(0);
            ReflectionTestUtils.setField(application, "id", 7L);
            return application;
        });
        Instant before = Instant.now();

        ApplicationResponse response = jobApplicationService.apply(5L, new ApplicationCreateRequest(
                "  Nguyen Van A  ",
                "  User@Example.COM  ",
                "  https://cv.example/a.pdf  "
        ));

        assertThat(response.id()).isEqualTo(7L);
        assertThat(response.jobId()).isEqualTo(5L);
        assertThat(response.fullName()).isEqualTo("Nguyen Van A");
        assertThat(response.email()).isEqualTo("user@example.com");
        assertThat(response.cvUrl()).isEqualTo("https://cv.example/a.pdf");
        assertThat(response.appliedAt()).isNotNull().isAfterOrEqualTo(before);

        ArgumentCaptor<JobApplication> captor = ArgumentCaptor.forClass(JobApplication.class);
        verify(applicationRepository).saveAndFlush(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("user@example.com");
        assertThat(captor.getValue().getFullName()).isEqualTo("Nguyen Van A");
        assertThat(captor.getValue().getJob()).isSameAs(job);
    }

    @Test
    void apply_whenEmailAlreadyExistsForJob_throwsConflict() {
        Job job = job(5L, JobStatus.OPEN);
        when(jobRepository.findById(5L)).thenReturn(Optional.of(job));
        when(applicationRepository.existsByJobIdAndEmailIgnoreCase(5L, "user@example.com")).thenReturn(true);

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> jobApplicationService.apply(5L, request("user@example.com")))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(exception.getCode()).isEqualTo("DUPLICATE_APPLICATION");
                    assertThat(exception.getMessage()).contains("user@example.com");
                });

        verify(applicationRepository, never()).saveAndFlush(any(JobApplication.class));
    }

    @Test
    void apply_whenJobIsClosed_throwsConflict() {
        Job job = job(5L, JobStatus.CLOSED);
        when(jobRepository.findById(5L)).thenReturn(Optional.of(job));

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> jobApplicationService.apply(5L, request("user@example.com")))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(exception.getCode()).isEqualTo("JOB_CLOSED");
                });

        verifyNoInteractions(applicationRepository);
    }

    @Test
    void apply_whenJobDoesNotExist_throwsNotFound() {
        when(jobRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> jobApplicationService.apply(404L, request("user@example.com")))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(exception.getCode()).isEqualTo("RESOURCE_NOT_FOUND");
                });

        verifyNoInteractions(applicationRepository);
    }

    @Test
    void apply_whenDatabaseRejectsDuplicateConstraint_throwsDuplicateConflict() {
        Job job = job(5L, JobStatus.OPEN);
        when(jobRepository.findById(5L)).thenReturn(Optional.of(job));
        when(applicationRepository.existsByJobIdAndEmailIgnoreCase(5L, "user@example.com")).thenReturn(false);
        when(applicationRepository.saveAndFlush(any(JobApplication.class))).thenThrow(
                new DataIntegrityViolationException(
                        "could not execute statement",
                        new RuntimeException("Unique index UK_APPLICATIONS_JOB_EMAIL violated")
                )
        );

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> jobApplicationService.apply(5L, request("USER@example.com")))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(exception.getCode()).isEqualTo("DUPLICATE_APPLICATION");
                });
    }

    private ApplicationCreateRequest request(String email) {
        return new ApplicationCreateRequest("Nguyen Van A", email, "https://cv.example/a.pdf");
    }

    private Job job(Long id, JobStatus status) {
        Company company = new Company("Acme Tech", "Address", "https://acme.example");
        ReflectionTestUtils.setField(company, "id", 1L);
        Job job = new Job(
                "Backend Engineer",
                "Build APIs",
                new BigDecimal("1000.00"),
                new BigDecimal("2000.00"),
                "Ha Noi",
                status,
                company
        );
        ReflectionTestUtils.setField(job, "id", id);
        return job;
    }
}
