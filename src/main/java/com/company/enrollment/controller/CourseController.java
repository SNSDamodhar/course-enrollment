package com.company.enrollment.controller;

import com.company.enrollment.dto.CourseResponse;
import com.company.enrollment.dto.WaitlistResponse;
import com.company.enrollment.service.EnrollmentService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/courses")
@Validated
public class CourseController {

    private final EnrollmentService enrollmentService;

    public CourseController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @GetMapping("/{courseId}")
    public CourseResponse getCourse(
            @PathVariable @NotBlank(message = "Course ID is required")
            @Size(max = 64, message = "Course ID must not exceed 64 characters") String courseId) {
        return enrollmentService.getCourseDetails(courseId);
    }

    @GetMapping("/{courseId}/waitlist")
    public WaitlistResponse getWaitlist(
            @PathVariable @NotBlank(message = "Course ID is required")
            @Size(max = 64, message = "Course ID must not exceed 64 characters") String courseId) {
        return enrollmentService.getWaitlist(courseId);
    }
}
