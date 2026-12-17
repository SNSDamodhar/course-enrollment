package com.company.enrollment.model;

import java.util.Set;

public record Student(
        String id,
        String name,
        Set<String> completedPrerequisites
) {
    public Student {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Student ID is required");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Student name is required");
        }
        completedPrerequisites = completedPrerequisites == null
                ? Set.of()
                : Set.copyOf(completedPrerequisites);
    }
}
