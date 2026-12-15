package com.example.recruitment.service;

import com.example.recruitment.dto.JobFilter;
import com.example.recruitment.dto.JobRequest;
import com.example.recruitment.dto.JobResponse;
import com.example.recruitment.dto.PageResponse;
import com.example.recruitment.entity.Company;
import com.example.recruitment.entity.Job;
import com.example.recruitment.entity.JobStatus;
import com.example.recruitment.exception.ApiException;
import com.example.recruitment.repository.CompanyRepository;
import com.example.recruitment.repository.JobApplicationRepository;
import com.example.recruitment.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock
    private JobRepository jobRepository;

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @InjectMocks
    private JobService jobService;

    @Test
    void create_trimsFieldsAndLinksJobToCompany() {
        Company company = company(1L, "Acme Tech");
        when(companyRepository.findById(1L)).thenReturn(Optional.of(company));
        when(jobRepository.save(any(Job.class))).thenAnswer(invocation -> {
            Job job = invocation.getArgument(0);
            ReflectionTestUtils.setField(job, "id", 42L);
            ReflectionTestUtils.setField(job, "createdAt", Instant.parse("2026-01-02T00:00:00Z"));
            ReflectionTestUtils.setField(job, "updatedAt", Instant.parse("2026-01-02T00:00:00Z"));
            return job;
        });

        JobResponse response = jobService.create(jobRequest(
                "  Backend Engineer  ",
                "  Build REST APIs  ",
                "1000.00",
                "2000.00",
                "  Ha Noi  ",
                JobStatus.OPEN,
                1L
        ));

        assertThat(response.id()).isEqualTo(42L);
        assertThat(response.title()).isEqualTo("Backend Engineer");
        assertThat(response.description()).isEqualTo("Build REST APIs");
        assertThat(response.salaryFrom()).isEqualByComparingTo("1000.00");
        assertThat(response.salaryTo()).isEqualByComparingTo("2000.00");
        assertThat(response.location()).isEqualTo("Ha Noi");
        assertThat(response.status()).isEqualTo(JobStatus.OPEN);
        assertThat(response.companyId()).isEqualTo(1L);
        assertThat(response.companyName()).isEqualTo("Acme Tech");

        ArgumentCaptor<Job> captor = ArgumentCaptor.forClass(Job.class);
        verify(jobRepository).save(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("Backend Engineer");
        assertThat(captor.getValue().getDescription()).isEqualTo("Build REST APIs");
        assertThat(captor.getValue().getLocation()).isEqualTo("Ha Noi");
        assertThat(captor.getValue().getCompany()).isSameAs(company);
    }

    @Test
    void create_whenSalaryToIsLowerThanSalaryFrom_throwsBadRequest() {
        JobRequest request = jobRequest(
                "Backend Engineer",
                "Build REST APIs",
                "2000.00",
                "1000.00",
                "Ha Noi",
                JobStatus.OPEN,
                1L
        );

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> jobService.create(request))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.getCode()).isEqualTo("INVALID_SALARY_RANGE");
                });

        verifyNoInteractions(companyRepository, jobRepository);
    }

    @Test
    void create_whenCompanyDoesNotExist_throwsNotFound() {
        when(companyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> jobService.create(jobRequest(
                        "Backend Engineer",
                        "Build REST APIs",
                        "1000.00",
                        "2000.00",
                        "Ha Noi",
                        JobStatus.OPEN,
                        99L
                )))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(exception.getCode()).isEqualTo("RESOURCE_NOT_FOUND");
                });

        verify(jobRepository, never()).save(any(Job.class));
    }

    @Test
    void search_appliesPagingAndSortingAndReturnsPageMetadata() {
        Company company = company(1L, "Acme Tech");
        Job seniorJob = job(2L, "Senior Java Developer", "Spring Boot", "2000.00", "3000.00",
                "Ha Noi", JobStatus.OPEN, company);
        Page<Job> page = new PageImpl<>(List.of(seniorJob), PageRequest.of(1, 2), 3);
        when(jobRepository.findAll(ArgumentMatchers.<Specification<Job>>any(), any(Pageable.class)))
                .thenReturn(page);

        PageResponse<JobResponse> response = jobService.search(
                new JobFilter("java", "ha noi", JobStatus.OPEN),
                1,
                2,
                "salaryFrom,desc"
        );

        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).id()).isEqualTo(2L);
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(3);
        assertThat(response.totalPages()).isEqualTo(2);
        assertThat(response.first()).isFalse();
        assertThat(response.last()).isTrue();

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(jobRepository).findAll(ArgumentMatchers.<Specification<Job>>any(), captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(2);
        Sort.Order order = pageable.getSort().getOrderFor("salaryFrom");
        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void search_usesNewestFirstByDefault() {
        when(jobRepository.findAll(ArgumentMatchers.<Specification<Job>>any(), any(Pageable.class)))
                .thenReturn(Page.empty());

        jobService.search(new JobFilter(null, null, null), 0, 20, null);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(jobRepository).findAll(ArgumentMatchers.<Specification<Job>>any(), captor.capture());
        Sort.Order order = captor.getValue().getSort().getOrderFor("createdAt");
        assertThat(order).isNotNull();
        assertThat(order.getDirection()).isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void search_whenSortFieldIsInvalid_throwsBadRequestBeforeQuerying() {
        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> jobService.search(new JobFilter(null, null, null), 0, 20, "companyName,asc"))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.getCode()).isEqualTo("INVALID_SORT");
                });

        verifyNoInteractions(jobRepository);
    }

    @Test
    void search_whenPageSizeIsTooLarge_throwsBadRequestBeforeQuerying() {
        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> jobService.search(new JobFilter(null, null, null), 0, 101, "createdAt,desc"))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(exception.getCode()).isEqualTo("INVALID_SIZE");
                });

        verifyNoInteractions(jobRepository);
    }

    @Test
    void update_replacesFieldsAndCanCloseJob() {
        Company oldCompany = company(1L, "Acme Tech");
        Company newCompany = company(2L, "New Corp");
        Job job = job(10L, "Backend Engineer", "Old description", "1000.00", "2000.00",
                "Ha Noi", JobStatus.OPEN, oldCompany);
        when(jobRepository.findDetailedById(10L)).thenReturn(Optional.of(job));
        when(companyRepository.findById(2L)).thenReturn(Optional.of(newCompany));
        when(jobRepository.saveAndFlush(any(Job.class))).thenAnswer(invocation -> invocation.getArgument(0));

        JobResponse response = jobService.update(10L, jobRequest(
                "  Senior Backend Engineer  ",
                "  New description  ",
                "1500.00",
                "2500.00",
                "  Da Nang  ",
                JobStatus.CLOSED,
                2L
        ));

        assertThat(response.title()).isEqualTo("Senior Backend Engineer");
        assertThat(response.description()).isEqualTo("New description");
        assertThat(response.salaryFrom()).isEqualByComparingTo("1500.00");
        assertThat(response.salaryTo()).isEqualByComparingTo("2500.00");
        assertThat(response.location()).isEqualTo("Da Nang");
        assertThat(response.status()).isEqualTo(JobStatus.CLOSED);
        assertThat(response.companyId()).isEqualTo(2L);
        assertThat(response.companyName()).isEqualTo("New Corp");
        assertThat(job.getStatus()).isEqualTo(JobStatus.CLOSED);
        verify(jobRepository).saveAndFlush(job);
    }

    @Test
    void delete_whenJobHasApplications_throwsConflictAndDoesNotDelete() {
        Company company = company(1L, "Acme Tech");
        Job job = job(10L, "Backend Engineer", "Description", "1000.00", "2000.00",
                "Ha Noi", JobStatus.OPEN, company);
        when(jobRepository.findDetailedById(10L)).thenReturn(Optional.of(job));
        when(jobApplicationRepository.existsByJobId(10L)).thenReturn(true);

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> jobService.delete(10L))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(exception.getCode()).isEqualTo("JOB_HAS_APPLICATIONS");
                });

        verify(jobRepository, never()).delete(any(Job.class));
    }

    @Test
    void findById_whenJobDoesNotExist_throwsNotFound() {
        when(jobRepository.findDetailedById(404L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> jobService.findById(404L))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(exception.getCode()).isEqualTo("RESOURCE_NOT_FOUND");
                    assertThat(exception.getMessage()).isEqualTo("Job not found with id 404");
                });
    }

    private JobRequest jobRequest(String title, String description, String salaryFrom, String salaryTo,
                                  String location, JobStatus status, Long companyId) {
        return new JobRequest(
                title,
                description,
                new BigDecimal(salaryFrom),
                new BigDecimal(salaryTo),
                location,
                status,
                companyId
        );
    }

    private Company company(Long id, String name) {
        Company company = new Company(name, "Address", "https://company.example");
        ReflectionTestUtils.setField(company, "id", id);
        return company;
    }

    private Job job(Long id, String title, String description, String salaryFrom, String salaryTo,
                    String location, JobStatus status, Company company) {
        Job job = new Job(
                title,
                description,
                new BigDecimal(salaryFrom),
                new BigDecimal(salaryTo),
                location,
                status,
                company
        );
        ReflectionTestUtils.setField(job, "id", id);
        ReflectionTestUtils.setField(job, "createdAt", Instant.parse("2026-01-02T00:00:00Z"));
        ReflectionTestUtils.setField(job, "updatedAt", Instant.parse("2026-01-02T00:00:00Z"));
        return job;
    }
}
