package com.company.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record StudentRequest(
        @NotBlank(message = "Student name is required")
        @Size(max = 100, message = "Student name must not exceed 100 characters")
        String name,
        @Size(max = 50, message = "Completed prerequisites must not exceed 50 items")
        Set<@NotBlank(message = "Prerequisite must not be blank")
            @Size(max = 64, message = "Prerequisite must not exceed 64 characters") String> completedPrerequisites
) {
}
