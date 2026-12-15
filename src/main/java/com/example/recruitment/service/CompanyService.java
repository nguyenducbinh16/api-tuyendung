package com.example.recruitment.service;

import com.example.recruitment.dto.CompanyRequest;
import com.example.recruitment.dto.CompanyResponse;
import com.example.recruitment.entity.Company;
import com.example.recruitment.exception.ApiException;
import com.example.recruitment.repository.CompanyRepository;
import com.example.recruitment.repository.JobRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;

    public CompanyService(CompanyRepository companyRepository, JobRepository jobRepository) {
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
    }

    public List<CompanyResponse> findAll() {
        return companyRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(this::toResponse)
                .toList();
    }

    public CompanyResponse findById(Long id) {
        return toResponse(getCompany(id));
    }

    @Transactional
    public CompanyResponse create(CompanyRequest request) {
        Company company = new Company(
                request.name().trim(),
                request.address().trim(),
                request.website().trim()
        );
        return toResponse(companyRepository.save(company));
    }

    @Transactional
    public CompanyResponse update(Long id, CompanyRequest request) {
        Company company = getCompany(id);
        company.update(
                request.name().trim(),
                request.address().trim(),
                request.website().trim()
        );
        return toResponse(companyRepository.saveAndFlush(company));
    }

    @Transactional
    public void delete(Long id) {
        Company company = getCompany(id);
        if (jobRepository.existsByCompanyId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "COMPANY_HAS_JOBS",
                    "Company " + id + " cannot be deleted because it still has jobs");
        }
        companyRepository.delete(company);
        companyRepository.flush();
    }

    private Company getCompany(Long id) {
        return companyRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                        "Company not found with id " + id));
    }

    private CompanyResponse toResponse(Company company) {
        return new CompanyResponse(
                company.getId(),
                company.getName(),
                company.getAddress(),
                company.getWebsite(),
                company.getCreatedAt(),
                company.getUpdatedAt()
        );
    }
}
