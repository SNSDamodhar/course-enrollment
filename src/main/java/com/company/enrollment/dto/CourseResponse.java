package com.company.enrollment.dto;

import java.util.List;

public record CourseResponse(
        String courseId,
        String courseName,
        int capacity,
        int enrolledCount,
        int availableSeats,
        List<String> enrolledStudents,
        List<String> waitlistedStudents
) {
}
