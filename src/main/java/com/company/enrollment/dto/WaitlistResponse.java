package com.company.enrollment.dto;

import java.util.List;

public record WaitlistResponse(
        String courseId,
        int waitlistCount,
        List<String> waitlistedStudents
) {
}
