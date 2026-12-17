package com.company.enrollment.dto;

import jakarta.validation.constraints.NotBlank;

public record EnrollmentRequest(
        @NotBlank(message = "Student ID is required")
        String studentId
) {
}
