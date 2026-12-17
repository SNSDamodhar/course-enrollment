package com.company.enrollment.service;

import com.company.enrollment.dto.CourseResponse;
import com.company.enrollment.dto.EnrollmentResponse;
import com.company.enrollment.dto.StudentRequest;
import com.company.enrollment.dto.WaitlistResponse;
import com.company.enrollment.exception.BusinessException;
import com.company.enrollment.model.EnrollmentStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EnrollmentWorkflowIntegrationTest {

    @Autowired
    private EnrollmentService enrollmentService;

    @Autowired
    private StudentService studentService;

    @Test
    @DisplayName("Enrolls up to capacity, waitlists overflow in FIFO order, and promotes earliest eligible learner on drop")
    void should_promoteFifoWaitlistedStudent_when_enrolledStudentDrops() {
        registerEligibleStudents("S1", "S2", "S3", "S4", "S5");

        assertThat(enrollmentService.enrollStudent("JAVA101", "S1").status()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(enrollmentService.enrollStudent("JAVA101", "S2").status()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(enrollmentService.enrollStudent("JAVA101", "S3").status()).isEqualTo(EnrollmentStatus.ENROLLED);

        EnrollmentResponse w1 = enrollmentService.enrollStudent("JAVA101", "S4");
        EnrollmentResponse w2 = enrollmentService.enrollStudent("JAVA101", "S5");
        assertThat(w1.status()).isEqualTo(EnrollmentStatus.WAITLISTED);
        assertThat(w1.waitlistPosition()).isEqualTo(1);
        assertThat(w2.status()).isEqualTo(EnrollmentStatus.WAITLISTED);
        assertThat(w2.waitlistPosition()).isEqualTo(2);

        EnrollmentResponse dropResponse = enrollmentService.dropStudent("JAVA101", "S2");
        assertThat(dropResponse.status()).isEqualTo(EnrollmentStatus.DROPPED);
        assertThat(dropResponse.promotedStudentIds()).containsExactly("S4");

        CourseResponse course = enrollmentService.getCourseDetails("JAVA101");
        assertThat(course.enrolledCount()).isEqualTo(3);
        assertThat(course.availableSeats()).isZero();
        assertThat(course.enrolledStudents()).containsExactly("S1", "S3", "S4");
        assertThat(course.waitlistedStudents()).containsExactly("S5");

        WaitlistResponse waitlist = enrollmentService.getWaitlist("JAVA101");
        assertThat(waitlist.waitlistCount()).isEqualTo(1);
        assertThat(waitlist.waitlistedStudents()).containsExactly("S5");
    }

    @Test
    @DisplayName("Skips and marks DROPPED a waitlisted student whose prerequisite was removed before promotion")
    void should_skipIneligibleWaitlistedStudentAndPromoteNext_when_seatOpens() {
        registerEligibleStudents("S1", "S2", "S3", "S4", "S5");

        enrollmentService.enrollStudent("JAVA101", "S1");
        enrollmentService.enrollStudent("JAVA101", "S2");
        enrollmentService.enrollStudent("JAVA101", "S3");
        enrollmentService.enrollStudent("JAVA101", "S4");
        enrollmentService.enrollStudent("JAVA101", "S5");

        // S4 loses prerequisite while waiting on the waitlist
        studentService.registerOrUpdateStudent("S4", new StudentRequest("Student S4", Set.of()));

        EnrollmentResponse dropResponse = enrollmentService.dropStudent("JAVA101", "S1");
        assertThat(dropResponse.promotedStudentIds()).containsExactly("S5");

        CourseResponse course = enrollmentService.getCourseDetails("JAVA101");
        assertThat(course.enrolledStudents()).containsExactly("S2", "S3", "S5");
        assertThat(course.waitlistedStudents()).isEmpty();
    }

    @Test
    @DisplayName("Maintains capacity and zero duplicate records under concurrent enrollment requests")
    void should_preserveCapacityAndNoDuplicates_when_concurrentEnrollmentsOccur() throws Exception {
        int totalStudents = 12;
        for (int i = 1; i <= totalStudents; i++) {
            studentService.registerOrUpdateStudent(
                    "CONC" + i,
                    new StudentRequest("Concurrent " + i, Set.of("CORE_JAVA"))
            );
        }

        ExecutorService pool = Executors.newFixedThreadPool(totalStudents);
        CountDownLatch readyLatch = new CountDownLatch(totalStudents);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<Future<EnrollmentResponse>> futures = new ArrayList<>();

        for (int i = 1; i <= totalStudents; i++) {
            String studentId = "CONC" + i;
            Callable<EnrollmentResponse> task = () -> {
                readyLatch.countDown();
                startLatch.await(5, TimeUnit.SECONDS);
                return enrollmentService.enrollStudent("JAVA101", studentId);
            };
            futures.add(pool.submit(task));
        }

        assertThat(readyLatch.await(5, TimeUnit.SECONDS)).isTrue();
        startLatch.countDown();

        int enrolled = 0;
        int waitlisted = 0;
        for (Future<EnrollmentResponse> future : futures) {
            EnrollmentResponse res = future.get(5, TimeUnit.SECONDS);
            if (res.status() == EnrollmentStatus.ENROLLED) {
                enrolled++;
            } else if (res.status() == EnrollmentStatus.WAITLISTED) {
                waitlisted++;
            }
        }
        pool.shutdown();
        assertThat(pool.awaitTermination(5, TimeUnit.SECONDS)).isTrue();

        CourseResponse course = enrollmentService.getCourseDetails("JAVA101");
        assertThat(enrolled).isEqualTo(3);
        assertThat(waitlisted).isEqualTo(totalStudents - 3);
        assertThat(course.enrolledCount()).isEqualTo(3);
        assertThat(course.enrolledStudents()).hasSize(3).doesNotHaveDuplicates();
        assertThat(course.waitlistedStudents()).hasSize(totalStudents - 3).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("Rejects repeated drops without corrupting course capacity or waitlist")
    void should_keepStateConsistent_when_duplicateDropRequested() {
        registerEligibleStudents("S1", "S2", "S3", "S4");
        enrollmentService.enrollStudent("JAVA101", "S1");
        enrollmentService.enrollStudent("JAVA101", "S2");
        enrollmentService.enrollStudent("JAVA101", "S3");
        enrollmentService.enrollStudent("JAVA101", "S4");

        enrollmentService.dropStudent("JAVA101", "S1");

        assertThatThrownBy(() -> enrollmentService.dropStudent("JAVA101", "S1"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Student has already dropped this course");

        CourseResponse course = enrollmentService.getCourseDetails("JAVA101");
        assertThat(course.enrolledStudents()).containsExactly("S2", "S3", "S4");
        assertThat(course.waitlistedStudents()).isEmpty();
    }

    private void registerEligibleStudents(String... ids) {
        for (String id : ids) {
            studentService.registerOrUpdateStudent(
                    id, new StudentRequest("Student " + id, Set.of("CORE_JAVA"))
            );
        }
    }
}
