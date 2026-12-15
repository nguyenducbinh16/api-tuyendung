package com.example.recruitment.service;

import com.example.recruitment.dto.CompanyRequest;
import com.example.recruitment.dto.CompanyResponse;
import com.example.recruitment.entity.Company;
import com.example.recruitment.exception.ApiException;
import com.example.recruitment.repository.CompanyRepository;
import com.example.recruitment.repository.JobRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompanyServiceTest {

    @Mock
    private CompanyRepository companyRepository;

    @Mock
    private JobRepository jobRepository;

    @InjectMocks
    private CompanyService companyService;

    @Test
    void create_trimsInputAndReturnsSavedCompany() {
        when(companyRepository.save(any(Company.class))).thenAnswer(invocation -> {
            Company company = invocation.getArgument(0);
            ReflectionTestUtils.setField(company, "id", 10L);
            ReflectionTestUtils.setField(company, "createdAt", Instant.parse("2026-01-01T00:00:00Z"));
            ReflectionTestUtils.setField(company, "updatedAt", Instant.parse("2026-01-01T00:00:00Z"));
            return company;
        });

        CompanyResponse response = companyService.create(new CompanyRequest(
                "  Acme Tech  ",
                "  1 Main Street  ",
                "  https://acme.example  "
        ));

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.name()).isEqualTo("Acme Tech");
        assertThat(response.address()).isEqualTo("1 Main Street");
        assertThat(response.website()).isEqualTo("https://acme.example");
        assertThat(response.createdAt()).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));

        ArgumentCaptor<Company> captor = ArgumentCaptor.forClass(Company.class);
        verify(companyRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Acme Tech");
        assertThat(captor.getValue().getAddress()).isEqualTo("1 Main Street");
        assertThat(captor.getValue().getWebsite()).isEqualTo("https://acme.example");
    }

    @Test
    void update_changesCompanyFields() {
        Company company = company(5L);
        when(companyRepository.findById(5L)).thenReturn(Optional.of(company));
        when(companyRepository.saveAndFlush(any(Company.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CompanyResponse response = companyService.update(5L, new CompanyRequest(
                "  New Name  ",
                "  New Address  ",
                "  https://new.example  "
        ));

        assertThat(response.name()).isEqualTo("New Name");
        assertThat(response.address()).isEqualTo("New Address");
        assertThat(response.website()).isEqualTo("https://new.example");
        assertThat(company.getName()).isEqualTo("New Name");
        verify(companyRepository).saveAndFlush(company);
    }

    @Test
    void findById_whenCompanyDoesNotExist_throwsNotFound() {
        when(companyRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> companyService.findById(404L))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(exception.getCode()).isEqualTo("RESOURCE_NOT_FOUND");
                    assertThat(exception.getMessage()).isEqualTo("Company not found with id 404");
                });
    }

    @Test
    void delete_whenCompanyStillHasJobs_throwsConflictAndDoesNotDelete() {
        Company company = company(7L);
        when(companyRepository.findById(7L)).thenReturn(Optional.of(company));
        when(jobRepository.existsByCompanyId(7L)).thenReturn(true);

        assertThatExceptionOfType(ApiException.class)
                .isThrownBy(() -> companyService.delete(7L))
                .satisfies(exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(exception.getCode()).isEqualTo("COMPANY_HAS_JOBS");
                });

        verify(companyRepository, never()).delete(any(Company.class));
        verify(companyRepository, never()).flush();
    }

    private Company company(Long id) {
        Company company = new Company("Acme Tech", "1 Main Street", "https://acme.example");
        ReflectionTestUtils.setField(company, "id", id);
        ReflectionTestUtils.setField(company, "createdAt", Instant.parse("2026-01-01T00:00:00Z"));
        ReflectionTestUtils.setField(company, "updatedAt", Instant.parse("2026-01-01T00:00:00Z"));
        return company;
    }
}
