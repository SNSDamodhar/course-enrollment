package com.company.enrollment.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Set;

public record StudentRequest(
        @NotBlank(message = "Student name is required")
        String name,
        Set<String> completedPrerequisites
) {
}
