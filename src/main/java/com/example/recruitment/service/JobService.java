package com.example.recruitment.service;

import com.example.recruitment.dto.JobFilter;
import com.example.recruitment.dto.JobRequest;
import com.example.recruitment.dto.JobResponse;
import com.example.recruitment.dto.PageResponse;
import com.example.recruitment.entity.Company;
import com.example.recruitment.entity.Job;
import com.example.recruitment.exception.ApiException;
import com.example.recruitment.repository.CompanyRepository;
import com.example.recruitment.repository.JobApplicationRepository;
import com.example.recruitment.repository.JobRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class JobService {

    public static final int MAX_PAGE_SIZE = 100;

    private static final String DEFAULT_SORT = "createdAt,desc";
    private static final Map<String, String> SORTABLE_FIELDS = sortableFields();

    private final JobRepository jobRepository;
    private final CompanyRepository companyRepository;
    private final JobApplicationRepository jobApplicationRepository;

    public JobService(JobRepository jobRepository,
                      CompanyRepository companyRepository,
                      JobApplicationRepository jobApplicationRepository) {
        this.jobRepository = jobRepository;
        this.companyRepository = companyRepository;
        this.jobApplicationRepository = jobApplicationRepository;
    }

    public PageResponse<JobResponse> search(JobFilter filter, int page, int size, String sort) {
        validatePaging(page, size);
        Pageable pageable = PageRequest.of(page, size, parseSort(sort));
        Specification<Job> specification = JobSpecifications.withFilters(filter);
        Page<Job> jobs = jobRepository.findAll(specification, pageable);
        return PageResponse.from(jobs.map(this::toResponse));
    }

    public JobResponse findById(Long id) {
        return toResponse(getJob(id));
    }

    @Transactional
    public JobResponse create(JobRequest request) {
        validateSalaryRange(request.salaryFrom(), request.salaryTo());
        Company company = getCompany(request.companyId());
        Job job = new Job(
                request.title().trim(),
                request.description().trim(),
                request.salaryFrom(),
                request.salaryTo(),
                request.location().trim(),
                request.status(),
                company
        );
        return toResponse(jobRepository.save(job));
    }

    @Transactional
    public JobResponse update(Long id, JobRequest request) {
        Job job = getJob(id);
        validateSalaryRange(request.salaryFrom(), request.salaryTo());
        Company company = getCompany(request.companyId());
        job.update(
                request.title().trim(),
                request.description().trim(),
                request.salaryFrom(),
                request.salaryTo(),
                request.location().trim(),
                request.status(),
                company
        );
        return toResponse(jobRepository.saveAndFlush(job));
    }

    @Transactional
    public void delete(Long id) {
        Job job = getJob(id);
        if (jobApplicationRepository.existsByJobId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "JOB_HAS_APPLICATIONS",
                    "Job " + id + " cannot be deleted because it still has applications");
        }
        jobRepository.delete(job);
        jobRepository.flush();
    }

    private Job getJob(Long id) {
        return jobRepository.findDetailedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                        "Job not found with id " + id));
    }

    private Company getCompany(Long id) {
        return companyRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                        "Company not found with id " + id));
    }

    private void validatePaging(int page, int size) {
        if (page < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE",
                    "page must be greater than or equal to 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SIZE",
                    "size must be between 1 and " + MAX_PAGE_SIZE);
        }
    }

    private void validateSalaryRange(BigDecimal salaryFrom, BigDecimal salaryTo) {
        if (salaryFrom == null || salaryTo == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SALARY_RANGE",
                    "salaryFrom and salaryTo are required");
        }
        if (salaryFrom.signum() < 0 || salaryTo.signum() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SALARY_RANGE",
                    "salaryFrom and salaryTo must be greater than or equal to 0");
        }
        if (salaryTo.compareTo(salaryFrom) < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SALARY_RANGE",
                    "salaryTo must be greater than or equal to salaryFrom");
        }
    }

    private Sort parseSort(String sort) {
        String raw = (sort == null || sort.isBlank()) ? DEFAULT_SORT : sort;
        String[] parts = raw.split(",", -1);
        if (parts.length > 2) {
            throw invalidSort(raw);
        }

        String requestedField = parts[0].trim();
        String field = SORTABLE_FIELDS.get(requestedField.toLowerCase(Locale.ROOT));
        if (field == null) {
            throw invalidSort(raw);
        }

        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length == 2) {
            String requestedDirection = parts[1].trim().toLowerCase(Locale.ROOT);
            if ("asc".equals(requestedDirection)) {
                direction = Sort.Direction.ASC;
            } else if ("desc".equals(requestedDirection)) {
                direction = Sort.Direction.DESC;
            } else {
                throw invalidSort(raw);
            }
        }
        return Sort.by(direction, field);
    }

    private ApiException invalidSort(String sort) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SORT",
                "Invalid sort '" + sort + "'. Use field,asc|desc with one of: " + SORTABLE_FIELDS.values());
    }

    private static Map<String, String> sortableFields() {
        Map<String, String> fields = new LinkedHashMap<>();
        fields.put("id", "id");
        fields.put("title", "title");
        fields.put("salaryfrom", "salaryFrom");
        fields.put("salaryto", "salaryTo");
        fields.put("location", "location");
        fields.put("status", "status");
        fields.put("createdat", "createdAt");
        fields.put("updatedat", "updatedAt");
        return Collections.unmodifiableMap(fields);
    }

    private JobResponse toResponse(Job job) {
        return new JobResponse(
                job.getId(),
                job.getTitle(),
                job.getDescription(),
                job.getSalaryFrom(),
                job.getSalaryTo(),
                job.getLocation(),
                job.getStatus(),
                job.getCompany().getId(),
                job.getCompany().getName(),
                job.getCreatedAt(),
                job.getUpdatedAt()
        );
    }
}
