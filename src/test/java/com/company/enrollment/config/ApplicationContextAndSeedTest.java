package com.company.enrollment.config;

import com.company.enrollment.CourseEnrollmentApplication;
import com.company.enrollment.dto.EnrollmentResponse;
import com.company.enrollment.model.EnrollmentStatus;
import com.company.enrollment.model.Student;
import com.company.enrollment.service.EnrollmentService;
import com.company.enrollment.service.StudentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ExtendWith(MockitoExtension.class)
class ApplicationContextAndSeedTest {

    @Autowired
    private CourseProperties courseProperties;

    @Autowired
    private EnrollmentService enrollmentService;

    @Mock
    private StudentService mockStudentService;

    @Test
    @DisplayName("Loads CourseProperties and seeds default students when default profile is active")
    void should_loadCoursePropertiesAndSeedStudents_when_defaultContextStarts() {
        assertThat(courseProperties.id()).isEqualTo("JAVA101");
        assertThat(courseProperties.name()).isEqualTo("Java Programming");
        assertThat(courseProperties.capacity()).isEqualTo(3);
        assertThat(courseProperties.requiredPrerequisite()).isEqualTo("CORE_JAVA");

        EnrollmentResponse response = enrollmentService.enrollStudent("JAVA101", "STU001");
        assertThat(response.status()).isEqualTo(EnrollmentStatus.ENROLLED);
    }

    @Test
    @DisplayName("DataInitializer registers all five seed students with expected prerequisites")
    void should_registerAllSeedStudents_when_dataInitializerRuns() throws Exception {
        DataInitializer initializer = new DataInitializer();
        ApplicationRunner runner = initializer.initializeStudents(mockStudentService);
        ApplicationArguments args = new DefaultApplicationArguments();

        runner.run(args);

        ArgumentCaptor<Student> captor = ArgumentCaptor.forClass(Student.class);
        verify(mockStudentService, times(5)).registerStudent(captor.capture());

        List<Student> registered = captor.getAllValues();
        assertThat(registered).extracting(Student::id)
                .containsExactly("STU001", "STU002", "STU003", "STU004", "STU005");
        assertThat(registered.get(0).completedPrerequisites()).containsExactly("CORE_JAVA");
        assertThat(registered.get(4).completedPrerequisites()).isEmpty();
    }

    @Test
    @DisplayName("CourseEnrollmentApplication main starts cleanly in non-web mode")
    void should_startApplicationCleanly_when_mainInvokedInNonWebMode() {
        CourseEnrollmentApplication.main(new String[]{
                "--spring.main.web-application-type=none",
                "--spring.profiles.active=test"
        });
    }
}
