package com.company.enrollment.model;

import java.util.Set;
import java.util.stream.Collectors;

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
        id = id.trim();
        name = name.trim();

        if (completedPrerequisites == null) {
            completedPrerequisites = Set.of();
        } else {
            // Validate before Set.copyOf because Set.copyOf throws NullPointerException on null elements.
            for (String prerequisite : completedPrerequisites) {
                if (prerequisite == null || prerequisite.isBlank()) {
                    throw new IllegalArgumentException("Prerequisites must not contain null or blank values");
                }
            }
            completedPrerequisites = completedPrerequisites.stream()
                    .map(String::trim)
                    .collect(Collectors.toUnmodifiableSet());
        }
    }
}
