# Course Enrollment & Waitlist System

A bounded Spring Boot service slice implementing single-course enrollment, dropping, prerequisite validation, and FIFO waitlist promotion with thread-safe in-memory state management.

---

## 1. About

This service manages enrollment and waitlist operations for a single configured course offering (by default `JAVA101` — **Java Programming**, capacity `3`, required prerequisite `CORE_JAVA`).

Key capabilities:
- **Enrollment & Capacity Management:** Enrolls eligible learners immediately when seats are available; places overflow learners onto a FIFO waitlist when full.
- **Prerequisite Enforcement:** Validates learner prerequisites before enrollment and again during waitlist promotion.
- **Automated FIFO Promotion:** Dropping an enrolled learner opens a seat and promotes the earliest eligible waitlisted learner.
- **Concurrency Safety:** Coordinates reads and writes using a `ReentrantReadWriteLock` inside the repository boundary.
- **Seed Data Initialization:** Pre-populates five sample students (`STU001`–`STU005`) at startup in non-test profiles when `app.seed-data.enabled=true`.

---

## 2. Techstack

| Layer | Technology |
|---|---|
| **Language** | Java 17 |
| **Framework** | Spring Boot 3.5.6 (`spring-boot-starter-web`, `spring-boot-starter-validation`) |
| **Web Server / JSON** | Embedded Apache Tomcat, Jackson (`@JsonInclude`) |
| **Persistence** | In-memory store (`InMemoryCourseStore`) with `ReentrantReadWriteLock` |
| **Build Tool** | Apache Maven (`pom.xml`) |
| **Testing** | JUnit 5, Mockito, AssertJ, Spring Boot Test (`MockMvc`, `@WebMvcTest`, `@SpringBootTest`) |

---

## 3. Setup Instructions

### Prerequisites
- **JDK 17** or higher (`java -version`)
- **Apache Maven 3.9+** (`mvn -version`)

### Steps
1. Clone or open the project directory:
   ```powershell
   cd course-enrollment-system
   ```
2. Verify dependencies and compile the project:
   ```powershell
   mvn clean compile
   ```
3. *(Optional)* Customize course configuration or seed data in `src/main/resources/application.yml`:
   ```yaml
   server:
     port: 8080

   app:
     seed-data:
       enabled: true
     course:
       id: JAVA101
       name: Java Programming
       capacity: 3
       required-prerequisite: CORE_JAVA
   ```

---

## 4. Execution Instructions

### Run the Application
Using Maven:
```powershell
mvn spring-boot:run
```

Or build an executable JAR and run it:
```powershell
mvn clean package
java -jar target/course-enrollment-system-1.0.0.jar
```

To start without pre-seeded students:
```powershell
java -jar target/course-enrollment-system-1.0.0.jar --app.seed-data.enabled=false
```

### Run Automated Tests
Run the full JUnit 5 & Mockito test suite:
```powershell
mvn test
```

Run a specific test class:
```powershell
mvn test -Dtest=EnrollmentServiceImplTest
mvn test -Dtest=EnrollmentWorkflowIntegrationTest
mvn test -Dtest=EnrollmentApiWebMvcTest
```

### Seeded Sample Students (Default Profile)
| Student ID | Name | Completed Prerequisites |
|---|---|---|
| `STU001` | Alice | `CORE_JAVA` |
| `STU002` | Bob | `CORE_JAVA` |
| `STU003` | Charlie | `CORE_JAVA` |
| `STU004` | David | `CORE_JAVA` |
| `STU005` | Emma | *(none)* |

---

## 5. Business Scenarios

1. **Enrollment with Available Capacity**
   - An eligible learner (holding `CORE_JAVA`) is enrolled immediately with status `ENROLLED`.
   - `enrolledCount` increases by 1 and `availableSeats` decreases by 1.
2. **Enrollment When Course Is Full (FIFO Waitlist)**
   - When `enrolledCount == capacity`, an eligible learner is placed at the tail of the waitlist with status `WAITLISTED` and a 1-based `waitlistPosition`.
3. **Duplicate Enrollment Prevention**
   - Requesting enrollment for an already `ENROLLED` student fails with `409 Conflict` (`ALREADY_ENROLLED`).
   - Requesting enrollment for an already `WAITLISTED` student fails with `409 Conflict` (`ALREADY_WAITLISTED`) and reports their current waitlist position.
4. **Prerequisite Failure**
   - A learner missing the required prerequisite (`CORE_JAVA`) is rejected immediately with `422 Unprocessable Entity` (`PREREQUISITE_NOT_MET`) and is never added to the waitlist.
5. **Drop & FIFO Waitlist Promotion**
   - Dropping an `ENROLLED` learner transitions their enrollment to `DROPPED`, frees a seat, and promotes the earliest eligible `WAITLISTED` learner to `ENROLLED` (returned in `promotedStudentIds`).
6. **Ineligible Waitlisted Learner Policy (Skip & Drop)**
   - If a waitlisted learner loses eligibility before promotion (e.g., prerequisites updated via `PUT /api/v1/students/{studentId}`), they are skipped when reaching the front of the queue, marked `DROPPED`, and promotion advances to the next eligible waitlisted learner.
7. **Re-Enrollment After Drop**
   - A learner whose prior enrollment status is `DROPPED` may enroll again if eligible (enrolling immediately if seats are open, or joining the waitlist tail if full).
8. **Invalid Requests & Repeated Drops**
   - Unknown course or student IDs return `404 Not Found` (`RESOURCE_NOT_FOUND`).
   - Dropping an already `DROPPED` student returns `409 Conflict` (`ALREADY_DROPPED`).
   - Dropping while `WAITLISTED` returns `409 Conflict` (`NOT_ENROLLED`).
   - Dropping with no enrollment record returns `409 Conflict` (`ENROLLMENT_NOT_FOUND`).
   - Blank path/body fields, malformed JSON, or `null`/blank prerequisite items return `400 Bad Request`.

---

## 6. API Endpoints

Base URL: `http://localhost:8080`

### 1. Get Course Details
- **GET** `/api/v1/courses/{courseId}`
- **Response (`200 OK`):**
  ```json
  {
    "courseId": "JAVA101",
    "courseName": "Java Programming",
    "capacity": 3,
    "enrolledCount": 3,
    "availableSeats": 0,
    "enrolledStudents": ["STU001", "STU002", "STU003"],
    "waitlistedStudents": ["STU004"]
  }
  ```

### 2. Get Course Waitlist
- **GET** `/api/v1/courses/{courseId}/waitlist`
- **Response (`200 OK`):**
  ```json
  {
    "courseId": "JAVA101",
    "waitlistCount": 1,
    "waitlistedStudents": ["STU004"]
  }
  ```

### 3. Enroll Student in Course
- **POST** `/api/v1/courses/{courseId}/enrollments`
- **Request Body:**
  ```json
  {
    "studentId": "STU001"
  }
  ```
- **Response (`201 Created`):**
  - When enrolled:
    ```json
    {
      "courseId": "JAVA101",
      "studentId": "STU001",
      "status": "ENROLLED",
      "message": "Enrollment successful",
      "enrolledCount": 1,
      "capacity": 3,
      "promotedStudentIds": []
    }
    ```
  - When waitlisted:
    ```json
    {
      "courseId": "JAVA101",
      "studentId": "STU004",
      "status": "WAITLISTED",
      "message": "Course is full. Student added to waitlist",
      "enrolledCount": 3,
      "capacity": 3,
      "waitlistPosition": 1,
      "promotedStudentIds": []
    }
    ```

### 4. Drop Student from Course
- **DELETE** `/api/v1/courses/{courseId}/enrollments/{studentId}`
- **Response (`200 OK`):**
  ```json
  {
    "courseId": "JAVA101",
    "studentId": "STU001",
    "status": "DROPPED",
    "message": "Student dropped successfully",
    "enrolledCount": 3,
    "capacity": 3,
    "promotedStudentIds": ["STU004"]
  }
  ```

### 5. Register or Update Student
- **PUT** `/api/v1/students/{studentId}`
- **Request Body:**
  ```json
  {
    "name": "Frank",
    "completedPrerequisites": ["CORE_JAVA"]
  }
  ```
- **Response:** `204 No Content`

### Standard Error Response (`ApiError`)
All `4xx` / `5xx` errors return a uniform JSON structure:
```json
{
  "timestamp": "2026-12-17T09:51:48.292Z",
  "status": 422,
  "error": "Unprocessable Entity",
  "code": "PREREQUISITE_NOT_MET",
  "message": "Student does not satisfy the required prerequisite: CORE_JAVA",
  "path": "/api/v1/courses/JAVA101/enrollments"
}
```

---

## 7. Limitations Summary

1. **In-Memory Persistence Only:** All course, student, and enrollment state lives in memory (`InMemoryCourseStore`) and is lost on restart; horizontal multi-instance deployment is not supported.
2. **Single-Course Offering Scope:** The store initializes a single `CourseOffering` from `app.course.*` with global enrolled/waitlisted sets; supporting multiple courses concurrently requires per-course seat and waitlist isolation.
3. **No Waitlist Withdrawal Endpoint:** `DELETE /api/v1/courses/{courseId}/enrollments/{studentId}` only permits `ENROLLED` students to drop; waitlisted learners cannot withdraw from the waitlist via API.
4. **Missing Individual `GET` Resource Endpoints:** `POST .../enrollments` sets a `Location` header pointing to `/api/v1/courses/{courseId}/enrollments/{studentId}`, and `PUT /api/v1/students/{studentId}` creates/updates students, but neither has a `GET` endpoint.
5. **No Audit History on Re-Enrollment & Silent Waitlist Eviction:** Re-enrolling a `DROPPED` student overwrites the prior `Enrollment` record, and ineligible waitlisted students skipped during promotion are transitioned to `DROPPED` without client notification.
6. **Coarse Non-Fair Locking & Last-Writer-Wins Student Updates:** A single non-fair `ReentrantReadWriteLock` serializes all mutations across students and enrollments, and concurrent `PUT /students/{studentId}` updates lack optimistic locking (`ETag`/versioning).
7. **Out-of-Scope Production Features:** Authentication/authorization, pagination on roster/waitlist responses, idempotency keys, OpenAPI/Swagger UI, and Actuator health endpoints are intentionally omitted for this bounded service slice.
