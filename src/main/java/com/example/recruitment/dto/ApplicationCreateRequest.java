package com.example.recruitment.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ApplicationCreateRequest(
        @NotBlank(message = "fullName is required")
        @Size(max = 150, message = "fullName must be at most 150 characters")
        String fullName,

        @NotBlank(message = "email is required")
        @Email(message = "email must be a valid email address")
        @Size(max = 255, message = "email must be at most 255 characters")
        String email,

        @NotBlank(message = "cvUrl is required")
        @Size(max = 500, message = "cvUrl must be at most 500 characters")
        @Pattern(regexp = "\\Ahttps?://\\S+\\z", message = "cvUrl must be a valid http(s) URL")
        String cvUrl
) {
}
