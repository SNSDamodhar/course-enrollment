package com.company.enrollment.repository;

import com.company.enrollment.config.CourseProperties;
import com.company.enrollment.model.CourseOffering;
import com.company.enrollment.model.Enrollment;
import com.company.enrollment.model.EnrollmentKey;
import com.company.enrollment.model.Student;
import org.springframework.stereotype.Repository;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

@Repository
class InMemoryCourseStore implements CourseEnrollmentRepository {

    private final CourseOffering course;
    private final Map<String, Student> students = new HashMap<>();
    private final Map<EnrollmentKey, Enrollment> enrollments = new HashMap<>();
    private final LinkedHashSet<String> enrolledStudents = new LinkedHashSet<>();
    private final LinkedHashSet<String> waitlistedStudents = new LinkedHashSet<>();

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final Lock readLock = lock.readLock();
    private final Lock writeLock = lock.writeLock();

    InMemoryCourseStore(CourseProperties properties) {
        this.course = new CourseOffering(
                properties.id(),
                properties.name(),
                properties.capacity(),
                properties.requiredPrerequisite()
        );
    }

    @Override
    public <T> T executeRead(Supplier<T> action) {
        readLock.lock();
        try {
            return action.get();
        } finally {
            readLock.unlock();
        }
    }

    @Override
    public <T> T executeWrite(Supplier<T> action) {
        writeLock.lock();
        try {
            return action.get();
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public void executeWrite(Runnable action) {
        writeLock.lock();
        try {
            action.run();
        } finally {
            writeLock.unlock();
        }
    }

    @Override
    public CourseOffering getCourse() {
        return course;
    }

    @Override
    public Student getStudent(String studentId) {
        return students.get(studentId);
    }

    @Override
    public void registerStudent(Student student) {
        Objects.requireNonNull(student, "Student must not be null");
        students.put(student.id(), student);
    }

    @Override
    public Enrollment getEnrollment(String courseId, String studentId) {
        return enrollments.get(new EnrollmentKey(courseId, studentId));
    }

    @Override
    public void saveEnrollment(Enrollment enrollment) {
        Objects.requireNonNull(enrollment, "Enrollment must not be null");
        enrollments.put(new EnrollmentKey(enrollment.courseId(), enrollment.studentId()), enrollment);
    }

    @Override
    public void addEnrolledStudent(String studentId) {
        enrolledStudents.add(studentId);
    }

    @Override
    public void removeEnrolledStudent(String studentId) {
        enrolledStudents.remove(studentId);
    }

    @Override
    public void addWaitlistedStudent(String studentId) {
        waitlistedStudents.add(studentId);
    }

    @Override
    public boolean isWaitlistEmpty() {
        return waitlistedStudents.isEmpty();
    }

    @Override
    public int getWaitlistCount() {
        return waitlistedStudents.size();
    }

    @Override
    public Optional<String> pollFirstWaitlistedStudent() {
        Iterator<String> iterator = waitlistedStudents.iterator();
        if (!iterator.hasNext()) {
            return Optional.empty();
        }
        String first = iterator.next();
        iterator.remove();
        return Optional.of(first);
    }

    @Override
    public int getWaitlistPosition(String studentId) {
        int position = 1;
        for (String id : waitlistedStudents) {
            if (id.equals(studentId)) {
                return position;
            }
            position++;
        }
        return -1;
    }

    @Override
    public int getEnrolledCount() {
        return enrolledStudents.size();
    }

    @Override
    public List<String> getEnrolledStudentIds() {
        return List.copyOf(enrolledStudents);
    }

    @Override
    public List<String> getWaitlistedStudentIds() {
        return List.copyOf(waitlistedStudents);
    }
}
