# Course Registration — AI Usage & Productivity Metrics Report

**Project:** `course-enrollment-system` (Java 17 / Spring Boot 3.5.6)  
**Report Date:** 2026-12-17  
**Data Policy:** This report records only directly observed artifacts, terminal/Surefire outputs, and prompts from this session. Unmeasured figures (such as pre-session prompt counts, baseline manual coding times, or JaCoCo coverage percentages) are explicitly marked **Not Measured** rather than estimated or fabricated.

---

## 1. AI-Assisted Development Activity Log (Measured from Session)

| # | Development Activity | AI Assistance Used | Number of Prompts | AI-Generated Output | My Manual Contribution | Validation Performed | Outcome |
|---|---|---|---|---|---|---|---|
| 1 | **Requirements Gap Analysis & Architecture Review** | Reviewed attached PDF requirements (`Course Waitlist`) against starter code | 1 *(Measured)* | Identified 25 prioritized action items across 6 categories (alignment, scenarios, edge cases, validation, standards, performance) | Provided requirements PDF; reviewed findings and scoped out Section 1 deliverables & Low-priority items for the implementation step | Static code & requirements inspection (no code modified) | Scope narrowed to Critical, High, and Medium code fixes |
| 2 | **Core Refactoring, Validation & Performance Fixes** | Implemented selected architectural, validation, concurrency, and `O(1)` waitlist improvements | 1 *(Measured)* | Modified 18 existing files and created 6 new files (`CourseProperties`, `WaitlistResponse`, `EnrollmentKey`, `CourseEnrollmentRepository`, `StudentService`, `StudentServiceImpl`) | Directed scope boundaries and approved targeting Critical/High/Medium fixes | `mvn clean compile test-compile` (26 main files compiled); `mvn package -DskipTests` (JAR built); live HTTP smoke test of 10 REST scenarios on port `18080` | All 10 smoke-test HTTP scenarios and compilation passed |
| 3 | **Automated Test Suite Authoring** | Generated JUnit 5 + Mockito unit, WebMvc, context, and concurrency tests | 1 *(Measured)* | Created 7 test classes (`DomainModelTest`, `InMemoryCourseStoreTest`, `StudentServiceImplTest`, `EnrollmentServiceImplTest`, `EnrollmentWorkflowIntegrationTest`, `EnrollmentApiWebMvcTest`, `ApplicationContextAndSeedTest`) | Defined test rules (JUnit 5 + Mockito, `@Test` + descriptions, `should_expectedBehavior_when_stateUnderTest`); executed `mvn test` locally and caught test failure | AI `mvn clean test` compiled 7 test files (canceled before completion); user's local Maven run caught 1 failure in `EnrollmentWorkflowIntegrationTest` | 1 concurrency test bug surfaced by user execution |
| 4 | **Build Check & Concurrency Test Debugging** | Inspected build logs and diagnosed reported test failure | 2 *(Measured)* | Diagnosed 8-thread pool vs. 12-task `CountDownLatch` deadlock in `should_preserveCapacityAndNoDuplicates_when_concurrentEnrollmentsOccur`; updated pool size to `totalStudents` (`12`) | Monitored local Maven run, supplied exact Surefire error snippet, and re-ran full test suite (`15:40:13`–`15:40:18`) | Local Maven Surefire execution recorded in `target/surefire-reports/*.txt`: 7 test suites, 56 tests run, 0 failures, 0 errors, 0 skipped | Concurrency test fixed; all 56 tests passed |
| 5 | **Senior Spring Boot Code Review** | Critical review across SOLID, thread safety, race conditions, exceptions, REST API, performance, bugs | 1 *(Measured)* | Documented concrete weaknesses (e.g., `CourseEnrollmentRepository` ISP violation, missing `GET .../enrollments/{studentId}` for `Location` header, unenforceable lock assertions, no waitlist withdrawal) | Requested critical, non-rubber-stamp review of the AI-refactored codebase | Static code inspection of refactored source and test compiler output | Improvement backlog documented (not yet implemented) |
| 6 | **Project Documentation (`README.md`)** | Drafted `README.md` covering 7 requested sections | 1 *(Measured)* | Created `README.md` (About, Techstack, Setup, Execution, Business Scenarios, API Endpoints, Limitations Summary) | Specified the 7 required sections and structure | Cross-checked commands, ports, properties, and endpoints against `pom.xml`, `application.yml`, and controllers | `README.md` created at repository root |
| 7 | **AI Usage & Metrics Reporting** | Compiled factual session metrics into `Course-Registration-Rubric-Score.md` | 1 *(Measured)* | Created `Course-Registration-Rubric-Score.md` | Supplied session constraints (factual only, distinguish measured vs. estimated, no invented time savings) | Verified counts against session prompt history, `git status`, and `target/surefire-reports/*.txt` | Report finalized |

---

## 2. Summary Metrics (Measured vs. Unmeasured)

### A. Prompt & Activity Metrics
| Metric | Value | Classification | Evidence / Basis |
|---|---|---|---|
| **Total prompts used (this AI session)** | **8** | **Measured** | Exact count of user requests in this session (`1` analysis + `1` implementation + `1` test generation + `2` build/test debug + `1` code review + `1` README + `1` metrics report) |
| **Total prompts used (pre-session starter creation)** | **Not Measured** | **Unknown / Not Provided** | No pre-session prompt history was provided; `git status` shows starter code and a pre-existing staged deletion of `EnrollmentServiceTest.java` |
| **Number of AI-assisted activities** | **7** *(including this report; 6 prior engineering activities)* | **Measured** | Rows 1–7 in Section 1 above |

### B. AI Suggestion Acceptance / Modification / Rejection Metrics
> **Transparency Note:** Individual micro-suggestions inside multi-file edits were not tracked with a per-line/per-item accept/reject counter. Below are the **only directly observed** acceptance, modification, and deferral figures from session decisions and repository state:

| Metric | Value | Classification | Evidence / Basis |
|---|---|---|---|
| **Number of AI suggestions accepted (scope / file level)** | **Partial — See Evidence** | **Measured at Scope/File Level; Granular Count Not Measured** | - Prompt 1: **18** of **25** identified action items selected for implementation (Critical/High/Medium fixes).<br>- Prompt 2: All **24** main Java/config file changes (`18` modified, `6` created) retained in working tree.<br>- Prompt 3: **6** of **7** generated test files retained without modification.<br>- Prompt 7: `README.md` accepted as generated (1 file). |
| **Number of AI suggestions modified or rejected / deferred** | **1 test file modified; 7 initial action items deferred/excluded; Prompt 6 review backlog unapplied** | **Measured at Scope/File Level; Granular Count Not Measured** | - **Modified:** `1` test file (`EnrollmentWorkflowIntegrationTest.java`) updated after user test run exposed fixed-pool latch failure.<br>- **Excluded / Deferred in Prompt 2:** **7** items from Prompt 1 (Section 1 deliverables #1–#4 and Low-severity items #13, #17, #22); `README.md` and this metrics report were later requested in Prompts 7–8.<br>- **Pending / Not Applied:** Prompt 6 code review recommendations remain unimplemented. |

### C. Build & Test Execution Metrics
| Metric | Value | Classification | Evidence / Basis |
|---|---|---|---|
| **Build status (`mvn clean compile test-compile`)** | **PASSED** (`26` main files, `7` test files) | **Measured** | Verified via Maven compiler output (`1` `javac` unchecked-operations note in `EnrollmentServiceImplTest.java`) |
| **Package status (`mvn package -DskipTests`)** | **PASSED** (`course-enrollment-system-1.0.0.jar`) | **Measured** | Verified via Maven package run prior to smoke testing |
| **Live HTTP smoke test (10 REST calls on port `18080`)** | **10 / 10 Passed** | **Measured** | Executed against packaged JAR (`COURSE_INIT`, `ENROLL_1`, `WAITLIST_4`, `WAITLIST_GET`, `DROP_1`, `DUP_DROP`, `INELIGIBLE`, `NULL_PREREQ`, `UNKNOWN_DROP`, `DUP_ENROLL`) |
| **Test cases executed (latest Surefire run)** | **56** across **7** test classes | **Measured** | `target/surefire-reports/*.txt` (`2026-12-17 15:40:13`–`15:40:18`) |
| **Tests passed (latest Surefire run)** | **56** | **Measured** | `DomainModelTest` (12), `InMemoryCourseStoreTest` (6), `StudentServiceImplTest` (3), `EnrollmentServiceImplTest` (14), `EnrollmentWorkflowIntegrationTest` (4), `EnrollmentApiWebMvcTest` (14), `ApplicationContextAndSeedTest` (3) |
| **Tests failed / errors / skipped (latest Surefire run)** | **0 failed / 0 errors / 0 skipped** | **Measured** | `target/surefire-reports/*.txt` (`2026-12-17 15:40:13`–`15:40:18`) |
| **Tests failed (prior pre-fix run)** | **1 failed** (`EnrollmentWorkflowIntegrationTest`: 4 run, 1 failed) | **Measured** | User-reported failure in `should_preserveCapacityAndNoDuplicates_when_concurrentEnrollmentsOccur` (`5.058 s`), resolved by sizing executor pool to `12` |
| **Code coverage percentage (Line / Branch %)** | **Not Measured** | **Unknown (No Coverage Tool Configured)** | `pom.xml` has no JaCoCo plugin (`org.jacoco` not present in local Maven cache or `target/`). Although tests target all major classes and branches, actual `%` coverage is **unverified**. |

### D. Productivity & Time Savings
| Metric | Value | Classification | Notes |
|---|---|---|---|
| **Measured session duration / time saved** | **Not Measured** | **No Baseline Data** | No stopwatch timing or manual-implementation baseline was recorded; therefore, no productivity multiplier or hours-saved claim is made. |
| **Assessment reference timebox** | `7–8 hours` | **Reference Only (From Prompt PDF)** | Documented target effort in the assessment specification, not an observed measurement. |

---

## 3. Breakdown of Latest Surefire Test Execution (`2026-12-17 15:40`)

| Test Class | Tests Run | Passed | Failed | Errors | Skipped | Elapsed Time |
|---|---:|---:|---:|---:|---:|---:|
| `ApplicationContextAndSeedTest` | 3 | 3 | 0 | 0 | 0 | 8.542 s |
| `EnrollmentApiWebMvcTest` | 14 | 14 | 0 | 0 | 0 | 2.048 s |
| `DomainModelTest` | 12 | 12 | 0 | 0 | 0 | 0.147 s |
| `InMemoryCourseStoreTest` | 6 | 6 | 0 | 0 | 0 | 0.052 s |
| `EnrollmentServiceImplTest` | 14 | 14 | 0 | 0 | 0 | 0.281 s |
| `EnrollmentWorkflowIntegrationTest` | 4 | 4 | 0 | 0 | 0 | 2.273 s |
| `StudentServiceImplTest` | 3 | 3 | 0 | 0 | 0 | 0.027 s |
| **Total** | **56** | **56** | **0** | **0** | **0** | **13.370 s** *(sum of suite durations)* |

---

## 4. Key Engineering Lessons Observed

1. **AI-generated concurrency tests require independent execution and review:** AI initially sized the fixed thread pool (`8`) smaller than the `CountDownLatch` participant count (`12`), causing a deterministic 5-second latch timeout caught only when you executed `mvn test`.
2. **Code review remains essential after AI refactoring:** Even after refactoring and passing all 56 tests, independent review exposed a broken `Location` URI (`POST .../enrollments` pointing to an unimplemented `GET`), missing waitlist withdrawal, and `CourseEnrollmentRepository` ISP coupling.
3. **Coverage claims require tooling:** Without `jacoco-maven-plugin` configured in `pom.xml`, 100% coverage cannot be claimed as a measured fact.
