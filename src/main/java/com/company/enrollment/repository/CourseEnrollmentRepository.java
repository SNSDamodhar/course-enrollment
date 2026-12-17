package com.company.enrollment.repository;

import com.company.enrollment.model.CourseOffering;
import com.company.enrollment.model.Enrollment;
import com.company.enrollment.model.Student;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public interface CourseEnrollmentRepository {

    <T> T executeRead(Supplier<T> action);

    <T> T executeWrite(Supplier<T> action);

    void executeWrite(Runnable action);

    CourseOffering getCourse();

    Student getStudent(String studentId);

    void registerStudent(Student student);

    Enrollment getEnrollment(String courseId, String studentId);

    void saveEnrollment(Enrollment enrollment);

    void addEnrolledStudent(String studentId);

    void removeEnrolledStudent(String studentId);

    void addWaitlistedStudent(String studentId);

    boolean isWaitlistEmpty();

    int getWaitlistCount();

    Optional<String> pollFirstWaitlistedStudent();

    int getWaitlistPosition(String studentId);

    int getEnrolledCount();

    List<String> getEnrolledStudentIds();

    List<String> getWaitlistedStudentIds();
}
