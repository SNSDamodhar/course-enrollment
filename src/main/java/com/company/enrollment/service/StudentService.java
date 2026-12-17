package com.company.enrollment.service;

import com.company.enrollment.dto.StudentRequest;
import com.company.enrollment.model.Student;

public interface StudentService {

    void registerOrUpdateStudent(String studentId, StudentRequest request);

    void registerStudent(Student student);
}
