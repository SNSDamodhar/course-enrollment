package com.company.enrollment;

import com.company.enrollment.dto.EnrollmentResponse;
import com.company.enrollment.exception.BusinessException;
import com.company.enrollment.exception.ResourceNotFoundException;
import com.company.enrollment.model.EnrollmentStatus;
import com.company.enrollment.model.Student;
import com.company.enrollment.repository.InMemoryCourseStore;
import com.company.enrollment.service.EnrollmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class EnrollmentServiceTest {

    private InMemoryCourseStore store;
    private EnrollmentServiceImpl service;

    @BeforeEach
    void setUp() {
        store = new InMemoryCourseStore();
        service = new EnrollmentServiceImpl(store);
        registerEligibleStudents("S1", "S2", "S3", "S4", "S5", "S6");
    }

    private void registerEligibleStudents(String... ids) {
        for (String id : ids) {
            service.registerStudent(new Student(
                    id, "Student " + id, Set.of("CORE_JAVA")
            ));
        }
    }

    private void fillCourse() {
        service.enrollStudent("JAVA101", "S1");
        service.enrollStudent("JAVA101", "S2");
        service.enrollStudent("JAVA101", "S3");
    }

    @Test
    void shouldEnrollStudentWhenCapacityAvailable() {
        EnrollmentResponse response = service.enrollStudent("JAVA101", "S1");

        assertEquals(EnrollmentStatus.ENROLLED, response.status());
        assertEquals(1, response.enrolledCount());
        assertEquals(3, response.capacity());
    }

    @Test
    void shouldWaitlistStudentWhenCourseIsFull() {
        fillCourse();

        EnrollmentResponse response = service.enrollStudent("JAVA101", "S4");

        assertEquals(EnrollmentStatus.WAITLISTED, response.status());
        assertEquals(1, response.waitlistPosition());
        assertEquals(3, response.enrolledCount());
        assertEquals(List.of("S4"), service.getWaitlist("JAVA101"));
    }

    @Test
    void shouldRejectDuplicateEnrollmentAndDuplicateWaitlistRequest() {
        service.enrollStudent("JAVA101", "S1");
        assertThrows(
                BusinessException.class,
                () -> service.enrollStudent("JAVA101", "S1")
        );

        fillRemainingSeats();
        service.enrollStudent("JAVA101", "S4");

        assertThrows(
                BusinessException.class,
                () -> service.enrollStudent("JAVA101", "S4")
        );
        assertEquals(List.of("S4"), service.getWaitlist("JAVA101"));
    }

    private void fillRemainingSeats() {
        service.enrollStudent("JAVA101", "S2");
        service.enrollStudent("JAVA101", "S3");
    }

    @Test
    void shouldPromoteWaitlistedStudentsInFifoOrder() {
        fillCourse();
        service.enrollStudent("JAVA101", "S4");
        service.enrollStudent("JAVA101", "S5");

        EnrollmentResponse response = service.dropStudent("JAVA101", "S1");

        assertEquals(List.of("S4"), response.promotedStudentIds());
        assertEquals(List.of("S5"), service.getWaitlist("JAVA101"));
        assertEquals(3, store.getEnrolledCount());
    }

    @Test
    void shouldRejectStudentWithoutPrerequisite() {
        service.registerStudent(new Student("INELIGIBLE", "No Prerequisite", Set.of()));

        assertThrows(
                BusinessException.class,
                () -> service.enrollStudent("JAVA101", "INELIGIBLE")
        );
        assertEquals(0, store.getEnrolledCount());
        assertTrue(service.getWaitlist("JAVA101").isEmpty());
    }

    @Test
    void shouldSkipIneligibleStudentDuringPromotion() {
        fillCourse();
        service.enrollStudent("JAVA101", "S4");
        service.enrollStudent("JAVA101", "S5");

        // Update S4's profile to remove the required prerequisite.
        service.registerStudent(new Student("S4", "Student S4", Set.of()));

        EnrollmentResponse response = service.dropStudent("JAVA101", "S1");

        assertEquals(List.of("S5"), response.promotedStudentIds());
        assertFalse(service.getWaitlist("JAVA101").contains("S4"));
        assertEquals(EnrollmentStatus.DROPPED, store.getEnrollment("S4").status());
        assertEquals(3, store.getEnrolledCount());
    }

    @Test
    void shouldRejectDropForStudentWhoIsNotEnrolled() {
        assertThrows(
                BusinessException.class,
                () -> service.dropStudent("JAVA101", "S1")
        );
        assertEquals(0, store.getEnrolledCount());
    }

    @Test
    void shouldRejectRepeatedDrop() {
        service.enrollStudent("JAVA101", "S1");
        service.dropStudent("JAVA101", "S1");

        assertThrows(
                BusinessException.class,
                () -> service.dropStudent("JAVA101", "S1")
        );
        assertEquals(0, store.getEnrolledCount());
    }

    @Test
    void shouldRejectUnknownCourseAndStudent() {
        assertThrows(
                ResourceNotFoundException.class,
                () -> service.enrollStudent("UNKNOWN", "S1")
        );
        assertThrows(
                ResourceNotFoundException.class,
                () -> service.enrollStudent("JAVA101", "UNKNOWN")
        );
    }

    @Test
    void concurrentEnrollmentMustNeverExceedCapacity() throws Exception {
        int studentCount = 20;
        for (int i = 1; i <= studentCount; i++) {
            service.registerStudent(new Student(
                    "C" + i, "Concurrent Student " + i, Set.of("CORE_JAVA")
            ));
        }

        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<EnrollmentResponse>> futures = new ArrayList<>();

        try {
            for (int i = 1; i <= studentCount; i++) {
                int studentNumber = i;
                futures.add(executor.submit(() -> {
                    startSignal.await();
                    return service.enrollStudent("JAVA101", "C" + studentNumber);
                }));
            }

            startSignal.countDown();

            for (Future<EnrollmentResponse> future : futures) {
                future.get(5, TimeUnit.SECONDS);
            }

            assertEquals(3, store.getEnrolledCount());
            assertEquals(17, service.getWaitlist("JAVA101").size());
            assertEquals(20, store.getAllEnrollments().size());
        } finally {
            executor.shutdownNow();
        }
    }
}
