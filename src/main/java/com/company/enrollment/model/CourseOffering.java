package com.company.enrollment.model;

public record CourseOffering(
        String id,
        String name,
        int capacity,
        String requiredPrerequisite
) {
    public CourseOffering {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Course ID is required");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Course name is required");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("Course capacity must be greater than zero");
        }
        if (requiredPrerequisite == null || requiredPrerequisite.isBlank()) {
            throw new IllegalArgumentException("Required prerequisite is mandatory");
        }
        id = id.trim();
        name = name.trim();
        requiredPrerequisite = requiredPrerequisite.trim();
    }
}
