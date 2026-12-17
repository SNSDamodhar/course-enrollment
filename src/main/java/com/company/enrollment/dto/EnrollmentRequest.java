package com.company.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record EnrollmentRequest(
        @NotBlank(message = "Student ID is required")
        @Size(max = 64, message = "Student ID must not exceed 64 characters")
        String studentId
) {
}
