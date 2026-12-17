package com.company.enrollment.repository;

import com.company.enrollment.model.CourseOffering;
import com.company.enrollment.model.Enrollment;
import com.company.enrollment.model.Student;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@Component
public class InMemoryCourseStore {

    private final CourseOffering course = new CourseOffering(
            "JAVA101",
            "Java Programming",
            3,
            "CORE_JAVA"
    );

    private final Map<String, Student> students = new HashMap<>();
    private final Map<String, Enrollment> enrollments = new HashMap<>();
    private final LinkedHashSet<String> enrolledStudents = new LinkedHashSet<>();
    private final LinkedHashSet<String> waitlistedStudents = new LinkedHashSet<>();

    public CourseOffering getCourse() {
        return course;
    }

    public Student getStudent(String studentId) {
        return students.get(studentId);
    }

    public void registerStudent(Student student) {
        students.put(student.id(), student);
    }

    public Enrollment getEnrollment(String studentId) {
        return enrollments.get(studentId);
    }

    public void saveEnrollment(Enrollment enrollment) {
        enrollments.put(enrollment.studentId(), enrollment);
    }

    public void addEnrolledStudent(String studentId) {
        enrolledStudents.add(studentId);
    }

    public void removeEnrolledStudent(String studentId) {
        enrolledStudents.remove(studentId);
    }

    public void addWaitlistedStudent(String studentId) {
        waitlistedStudents.add(studentId);
    }

    public void removeWaitlistedStudent(String studentId) {
        waitlistedStudents.remove(studentId);
    }

    public int getEnrolledCount() {
        return enrolledStudents.size();
    }

    public List<String> getEnrolledStudentIds() {
        return List.copyOf(enrolledStudents);
    }

    public List<String> getWaitlistedStudentIds() {
        return List.copyOf(waitlistedStudents);
    }

    public Map<String, Enrollment> getAllEnrollments() {
        return Map.copyOf(enrollments);
    }
}
