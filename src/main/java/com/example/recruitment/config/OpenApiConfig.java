package com.example.recruitment.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI recruitmentOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Recruitment API")
                .version("v1")
                .description("""
                        Mini recruitment API: companies, jobs and job applications.

                        Errors always use the same JSON shape with status, code, message, path and fieldErrors.
                        Jobs can be filtered by keyword, location and status, paged (page starts at 0) and sorted
                        with the sort=field,asc|desc query parameter.
                        """));
    }
}
