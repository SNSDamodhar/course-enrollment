package com.company.enrollment.controller;

import com.company.enrollment.dto.CourseResponse;
import com.company.enrollment.service.EnrollmentService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/courses")
public class CourseController {

    private final EnrollmentService enrollmentService;

    public CourseController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @GetMapping("/{courseId}")
    public CourseResponse getCourse(@PathVariable String courseId) {
        return enrollmentService.getCourseDetails(courseId);
    }

    @GetMapping("/{courseId}/waitlist")
    public List<String> getWaitlist(@PathVariable String courseId) {
        return enrollmentService.getWaitlist(courseId);
    }
}
