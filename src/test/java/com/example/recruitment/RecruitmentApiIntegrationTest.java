package com.example.recruitment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Sql(scripts = "/sql/cleanup.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class RecruitmentApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void companyCrud_returnsExpectedStatusesAndUnifiedNotFoundError() throws Exception {
        MvcResult createResult = mockMvc.perform(post("/companies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyPayload("Acme Tech", "1 Main Street", "https://acme.example")))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Acme Tech"))
                .andExpect(jsonPath("$.website").value("https://acme.example"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andReturn();
        long companyId = readJson(createResult).get("id").asLong();

        mockMvc.perform(get("/companies/{id}", companyId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value("1 Main Street"));

        mockMvc.perform(put("/companies/{id}", companyId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyPayload("Acme Updated", "2 New Street", "https://new.acme.example")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme Updated"))
                .andExpect(jsonPath("$.address").value("2 New Street"))
                .andExpect(jsonPath("$.website").value("https://new.acme.example"));

        mockMvc.perform(get("/companies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Acme Updated"));

        mockMvc.perform(delete("/companies/{id}", companyId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/companies/{id}", companyId))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Company not found with id " + companyId))
                .andExpect(jsonPath("$.path").value("/companies/" + companyId))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors").isArray())
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void jobSearch_filtersPaginatesAndSortsResults() throws Exception {
        long companyId = createCompany("Acme Tech");
        createJob(companyId, "Java Backend Engineer", "Spring Boot and MySQL",
                "1000.00", "2000.00", "Ha Noi", "OPEN");
        createJob(companyId, "Senior Java Developer", "Distributed systems and Kafka",
                "2000.00", "3000.00", "Ha Noi, Vietnam", "OPEN");
        createJob(companyId, "Frontend Developer", "React and TypeScript",
                "800.00", "1200.00", "Ho Chi Minh", "CLOSED");

        mockMvc.perform(get("/jobs")
                        .param("keyword", "java")
                        .param("location", "ha noi")
                        .param("status", "OPEN")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sort", "salaryFrom,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Senior Java Developer"))
                .andExpect(jsonPath("$.content[0].companyName").value("Acme Tech"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/jobs")
                        .param("keyword", "java")
                        .param("location", "ha noi")
                        .param("status", "OPEN")
                        .param("page", "1")
                        .param("size", "1")
                        .param("sort", "salaryFrom,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Java Backend Engineer"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        mockMvc.perform(get("/jobs")
                        .param("status", "CLOSED")
                        .param("sort", "salaryTo,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Frontend Developer"));

        // Keyword also searches the company name, and filtering is case-insensitive.
        mockMvc.perform(get("/jobs").param("keyword", "ACME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));

        mockMvc.perform(get("/jobs").param("sort", "companyName,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_SORT"))
                .andExpect(jsonPath("$.path").value("/jobs"));

        mockMvc.perform(get("/jobs").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SIZE"));

        mockMvc.perform(get("/jobs").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PAGE"));

        mockMvc.perform(get("/jobs").param("status", "PAUSED"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));
    }

    @Test
    void applications_rejectDuplicateEmailsPerJobAndClosedJobs() throws Exception {
        long companyId = createCompany("Acme Tech");
        long jobId = createJob(companyId, "Backend Engineer", "Build REST APIs",
                "1000.00", "2000.00", "Ha Noi", "OPEN");

        mockMvc.perform(post("/jobs/{jobId}/applications", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationPayload("  Nguyen Van A  ", "Candidate@Example.com", "https://cv.example/a.pdf")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.jobId").value(jobId))
                .andExpect(jsonPath("$.fullName").value("Nguyen Van A"))
                .andExpect(jsonPath("$.email").value("candidate@example.com"))
                .andExpect(jsonPath("$.cvUrl").value("https://cv.example/a.pdf"))
                .andExpect(jsonPath("$.appliedAt").isNotEmpty());

        mockMvc.perform(post("/jobs/{jobId}/applications", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationPayload("Nguyen Van A", "candidate@example.com", "https://cv.example/b.pdf")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("DUPLICATE_APPLICATION"))
                .andExpect(jsonPath("$.message").value(
                        "An application with email 'candidate@example.com' already exists for this job"))
                .andExpect(jsonPath("$.path").value("/jobs/" + jobId + "/applications"));

        // The same email may apply to a different job.
        long secondJobId = createJob(companyId, "Cloud Engineer", "AWS and Terraform",
                "1500.00", "2500.00", "Da Nang", "OPEN");
        mockMvc.perform(post("/jobs/{jobId}/applications", secondJobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationPayload("Nguyen Van A", "candidate@example.com", "https://cv.example/a.pdf")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobId").value(secondJobId));

        mockMvc.perform(put("/jobs/{id}", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobPayload(companyId, "Backend Engineer", "Build REST APIs",
                                "1000.00", "2000.00", "Ha Noi", "CLOSED")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(post("/jobs/{jobId}/applications", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationPayload("Tran Van B", "other@example.com", "https://cv.example/b.pdf")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("JOB_CLOSED"))
                .andExpect(jsonPath("$.message").value(
                        "Job " + jobId + " is closed and no longer accepts applications"));

        mockMvc.perform(post("/jobs/{jobId}/applications", 999999)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationPayload("Le Van C", "c@example.com", "https://cv.example/c.pdf")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Job not found with id 999999"));
    }

    @Test
    void validationAndFrameworkErrors_useUnifiedJsonWithFieldErrors() throws Exception {
        MvcResult companyErrorResult = mockMvc.perform(post("/companies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","address":"","website":"not-a-url"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.path").value("/companies"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andReturn();
        JsonNode companyError = readJson(companyErrorResult);
        assertThat(fieldNames(companyError)).contains("name", "address", "website");
        assertThatCode(() -> Instant.parse(companyError.get("timestamp").asText()))
                .doesNotThrowAnyException();
        companyError.get("fieldErrors").forEach(error ->
                assertThat(error.get("message").asText()).isNotBlank());

        long companyId = createCompany("Acme Tech");

        mockMvc.perform(post("/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobPayload(companyId, "Backend Engineer", "Build REST APIs",
                                "2000.00", "1000.00", "Ha Noi", "OPEN")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_SALARY_RANGE"))
                .andExpect(jsonPath("$.message").value("salaryTo must be greater than or equal to salaryFrom"));

        MvcResult jobErrorResult = mockMvc.perform(post("/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "  ",
                                  "description": "Build REST APIs",
                                  "salaryFrom": 1000,
                                  "salaryTo": 2000,
                                  "location": "Ha Noi",
                                  "status": "OPEN",
                                  "companyId": %d
                                }
                                """.formatted(companyId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.path").value("/jobs"))
                .andReturn();
        assertThat(fieldNames(readJson(jobErrorResult))).contains("title");

        mockMvc.perform(post("/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());

        long jobId = createJob(companyId, "Backend Engineer", "Build REST APIs",
                "1000.00", "2000.00", "Ha Noi", "OPEN");

        MvcResult applicationErrorResult = mockMvc.perform(post("/jobs/{jobId}/applications", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Nguyen Van A","email":"not-an-email","cvUrl":"ftp://cv.example/a.pdf"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andReturn();
        assertThat(fieldNames(readJson(applicationErrorResult))).contains("email", "cvUrl");

        mockMvc.perform(delete("/companies"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"))
                .andExpect(jsonPath("$.path").value("/companies"));

        mockMvc.perform(post("/companies")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("not json"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));

        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("RESOURCE_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/does-not-exist"))
                .andExpect(jsonPath("$.fieldErrors").isEmpty());
    }

    @Test
    void deleteCompanyAndJobWithChildren_isRejectedWithConflict() throws Exception {
        long companyId = createCompany("Acme Tech");
        long jobId = createJob(companyId, "Backend Engineer", "Build REST APIs",
                "1000.00", "2000.00", "Ha Noi", "OPEN");

        mockMvc.perform(post("/jobs/{jobId}/applications", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applicationPayload("Nguyen Van A", "candidate@example.com", "https://cv.example/a.pdf")))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/jobs/{id}", jobId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("JOB_HAS_APPLICATIONS"))
                .andExpect(jsonPath("$.message").value(
                        "Job " + jobId + " cannot be deleted because it still has applications"));

        mockMvc.perform(delete("/companies/{id}", companyId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COMPANY_HAS_JOBS"))
                .andExpect(jsonPath("$.message").value(
                        "Company " + companyId + " cannot be deleted because it still has jobs"));
    }

    private long createCompany(String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/companies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(companyPayload(name, "1 Main Street", "https://acme.example")))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).get("id").asLong();
    }

    private long createJob(long companyId, String title, String description, String salaryFrom,
                           String salaryTo, String location, String status) throws Exception {
        MvcResult result = mockMvc.perform(post("/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobPayload(companyId, title, description, salaryFrom, salaryTo, location, status)))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result).get("id").asLong();
    }

    private String companyPayload(String name, String address, String website) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("name", name);
        payload.put("address", address);
        payload.put("website", website);
        return objectMapper.writeValueAsString(payload);
    }

    private String jobPayload(long companyId, String title, String description, String salaryFrom,
                              String salaryTo, String location, String status) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("title", title);
        payload.put("description", description);
        payload.put("salaryFrom", new BigDecimal(salaryFrom));
        payload.put("salaryTo", new BigDecimal(salaryTo));
        payload.put("location", location);
        payload.put("status", status);
        payload.put("companyId", companyId);
        return objectMapper.writeValueAsString(payload);
    }

    private String applicationPayload(String fullName, String email, String cvUrl) throws Exception {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("fullName", fullName);
        payload.put("email", email);
        payload.put("cvUrl", cvUrl);
        return objectMapper.writeValueAsString(payload);
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    private List<String> fieldNames(JsonNode error) {
        List<String> names = new ArrayList<>();
        error.path("fieldErrors").forEach(fieldError -> names.add(fieldError.path("field").asText()));
        return names;
    }
}
