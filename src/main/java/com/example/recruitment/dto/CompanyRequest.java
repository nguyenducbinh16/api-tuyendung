package com.example.recruitment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyRequest(
        @NotBlank(message = "name is required")
        @Size(max = 150, message = "name must be at most 150 characters")
        String name,

        @NotBlank(message = "address is required")
        @Size(max = 255, message = "address must be at most 255 characters")
        String address,

        @NotBlank(message = "website is required")
        @Size(max = 255, message = "website must be at most 255 characters")
        @Pattern(regexp = "\\Ahttps?://\\S+\\z", message = "website must be a valid http(s) URL")
        String website
) {
}
