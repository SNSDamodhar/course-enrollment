package com.company.enrollment.service;

import com.company.enrollment.dto.CourseResponse;
import com.company.enrollment.dto.EnrollmentResponse;
import com.company.enrollment.model.Student;

import java.util.List;

public interface EnrollmentService {

    EnrollmentResponse enrollStudent(String courseId, String studentId);

    EnrollmentResponse dropStudent(String courseId, String studentId);

    CourseResponse getCourseDetails(String courseId);

    List<String> getWaitlist(String courseId);

    void registerStudent(Student student);
}
