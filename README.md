---

## Application Setup and Testing Guide

### 1. Prerequisites

Ensure the following tools are available before starting the application.

| Tool | Version | Purpose |
|------|---------|---------|
| Java JDK | 17 or above | Application execution |
| Apache Maven | 3.9 or above | Build and dependency management |
| IntelliJ IDEA | Optional | Development and debugging |
| Postman | Optional | API testing |

Verify the installation using the following commands.

```bash
java -version
javac -version
mvn -version
```

### 2. How to Start the Application(Make sure you load as maven project)

#### Option 1 – Using Maven

Navigate to the project root directory containing `pom.xml`.

Build the application and execute all automated tests.

Navigate to the Waitlist folder

```bash
cd waitlist
```

```bash
mvn clean verify/ mvn clean install
```

Once the build is successful, start the application(WaitListApplication.Java).

```bash
java -jar target/course-waitlist.jar
```

#### Option 2 – Using the Executable JAR

The project includes a pre-built executable JAR.

```bash
java -jar dist/course-waitlist.jar
```

#### Option 3 – Using IntelliJ IDEA

1. Open IntelliJ IDEA.
2. Select File → Open.
3. Select the project's `pom.xml`.
4. Import the project as a Maven project.
5. Configure JDK 17 or above.
6. Navigate to `WaitlistApplication.java`.
7. Execute the `main()` method.

#### Expected Startup Output

```text
Listening at http://127.0.0.1:8080/api/course
```

#### Running on a Different Port

```bash
java -jar target/course-waitlist.jar 9090
```

#### Stopping the Application

Press `Ctrl + C` in the terminal or use the Stop button in IntelliJ.

> The application uses in-memory storage. Restarting the application resets all enrollment and waitlist data to its initial state.

---

## 3. Initial Application Configuration

The application initializes a single course offering with a predefined capacity and learner roster.

| Configuration | Value |
|---------------|-------|
| Course capacity | 2 |
| Default port | 8080 |
| Storage | In-memory |
| Waitlist policy | FIFO |
| Promotion | Automatic |
| Authentication | None — local prototype |
| Initial enrollment count | 0 |
| Initial waitlist count | 0 |

### Preconfigured Learners

| Learner ID | Prerequisite Completed | Eligibility |
|------------|------------------------|-------------|
| A | Yes | Eligible |
| B | Yes | Eligible |
| C | Yes | Eligible |
| D | Yes | Eligible |
| X | No | Ineligible |
| Z | Unknown | Invalid roster entry |

Learner IDs are case-sensitive.

Prerequisite eligibility is maintained internally through a trusted roster. Clients cannot modify their eligibility through public APIs.

---

## 4. API Testing Using Postman

### Base URL

```text
http://127.0.0.1:8080
```

### Request Configuration

| Property | Value |
|----------|-------|
| Authorization | No Auth |
| Request Body | None |
| Query Parameters | None |
| Response Format | JSON |

### Importing the Postman Collection

1. Start the application.
2. Open Postman Desktop.
3. Click Import.
4. Select `Waitlist.postman_collection.json`.
5. Verify the `baseUrl` collection variable.
6. Run the collection in the predefined order.
7. Validate the response status and response body.

The collection contains 14 requests with automated response assertions.

Restart the application before executing the entire collection again.

---

## 5. API Request and Response Examples

### 5.1 Retrieve Course Details

**Method:** GET

```text
http://127.0.0.1:8080/api/course
```

**Expected HTTP Status:** 200 OK

```json
{
  "capacity": 2,
  "seatsAvailable": 2,
  "enrolled": [],
  "waitlist": []
}
```

### 5.2 Enroll a Learner

**Method:** PUT

```text
http://127.0.0.1:8080/api/enrollments/A
```

**Expected HTTP Status:** 201 Created

```json
{
  "outcome": "ENROLLED",
  "promoted": null,
  "skipped": []
}
```

### 5.3 Join the Waitlist

Precondition: Learners A and B are already enrolled.

**Method:** PUT

```text
http://127.0.0.1:8080/api/enrollments/C
```

**Expected HTTP Status:** 201 Created

```json
{
  "outcome": "WAITLISTED",
  "promoted": null,
  "skipped": []
}
```

### 5.4 Drop an Enrolled Learner

Precondition: Learners A and B are enrolled, and C is waitlisted.

**Method:** DELETE

```text
http://127.0.0.1:8080/api/enrollments/A
```

**Expected HTTP Status:** 200 OK

```json
{
  "outcome": "DROPPED",
  "promoted": "C",
  "skipped": []
}
```

### 5.5 Validate the Updated Course State

**Method:** GET

```text
http://127.0.0.1:8080/api/course
```

**Expected HTTP Status:** 200 OK

```json
{
  "capacity": 2,
  "seatsAvailable": 0,
  "enrolled": ["B", "C"],
  "waitlist": []
}
```

---

## 6. Functional Test Scenarios

Execute the following scenarios sequentially on a freshly started application.

The enrollment endpoint follows the format `/api/enrollments/{learnerId}`.

| Test ID | Scenario | Request | Expected Status | Expected Outcome |
|---------|----------|---------|-----------------|------------------|
| TC-01 | Retrieve initial course state | GET /api/course | 200 | Two available seats |
| TC-02 | Enroll eligible learner | PUT A | 201 | ENROLLED |
| TC-03 | Duplicate enrollment | PUT A | 200 | ALREADY_ENROLLED |
| TC-04 | Enroll second learner | PUT B | 201 | ENROLLED |
| TC-05 | Enroll when capacity is full | PUT C | 201 | WAITLISTED |
| TC-06 | Add another waitlisted learner | PUT D | 201 | WAITLISTED |
| TC-07 | Duplicate waitlist request | PUT C | 200 | ALREADY_WAITLISTED |
| TC-08 | Enroll ineligible learner | PUT X | 422 | PREREQUISITE_NOT_MET |
| TC-09 | Enroll unknown learner | PUT Z | 404 | UNKNOWN_LEARNER |
| TC-10 | Enroll with blank ID | PUT %20 | 400 | INVALID_LEARNER |
| TC-11 | Drop waitlisted learner | DELETE C | 409 | NOT_ENROLLED |
| TC-12 | Drop enrolled learner | DELETE A | 200 | DROPPED, C promoted |
| TC-13 | Repeat the same drop | DELETE A | 409 | NOT_ENROLLED |
| TC-14 | Verify updated course state | GET /api/course | 200 | B and C enrolled, D waiting |
| TC-15 | Drop another enrolled learner | DELETE B | 200 | D promoted |
| TC-16 | Drop with empty waitlist | DELETE C | 200 | One seat available |
| TC-17 | Drop remaining learner | DELETE D | 200 | Two seats available |
| TC-18 | Ineligible learner with available capacity | PUT X | 422 | PREREQUISITE_NOT_MET |
| TC-19 | Re-enroll previously dropped learner | PUT A | 201 | ENROLLED |
| TC-20 | Restart application | GET /api/course after restart | 200 | Initial state restored |

### Expected State Transitions

| Operation | Enrolled | Waitlist | Available Seats |
|-----------|----------|----------|-----------------|
| Initial state | Empty | Empty | 2 |
| Enroll A | A | Empty | 1 |
| Enroll B | A, B | Empty | 0 |
| Enroll C | A, B | C | 0 |
| Enroll D | A, B | C, D | 0 |
| Duplicate enrollment C | A, B | C, D | 0 |
| Drop A | B, C | D | 0 |
| Duplicate drop A | B, C | D | 0 |
| Drop B | C, D | Empty | 0 |
| Drop C | D | Empty | 1 |
| Drop D | Empty | Empty | 2 |

---

## 7. Negative and Validation Test Scenarios

Each rejected request must preserve the existing enrollment count, course capacity and waitlist order.

| Test ID | Scenario | Expected Status | Expected Outcome |
|---------|----------|-----------------|------------------|
| TC-21 | Missing learner ID | 400 | INVALID_LEARNER |
| TC-22 | Empty or blank learner ID | 400 | INVALID_LEARNER |
| TC-23 | Leading whitespace in learner ID | 400 | INVALID_LEARNER |
| TC-24 | Trailing whitespace in learner ID | 400 | INVALID_LEARNER |
| TC-25 | Invalid path separator in learner ID | 400 | INVALID_LEARNER |
| TC-26 | Unknown learner enrollment | 404 | UNKNOWN_LEARNER |
| TC-27 | Unknown learner drop | 404 | UNKNOWN_LEARNER |
| TC-28 | Drop a learner who never enrolled | 409 | NOT_ENROLLED |
| TC-29 | Unsupported HTTP method | 405 | METHOD_NOT_ALLOWED |
| TC-30 | Invalid API endpoint | 404 | ROUTE_NOT_FOUND |
| TC-31 | Unexpected request body | 400 | NO_QUERY_OR_BODY_ALLOWED |
| TC-32 | Unexpected query parameters | 400 | NO_QUERY_OR_BODY_ALLOWED |
| TC-33 | Invalid learner ID case | 404 | UNKNOWN_LEARNER |
| TC-34 | Attempt to override prerequisite eligibility | 400 | NO_QUERY_OR_BODY_ALLOWED |

### Example Validation Requests

#### Invalid Learner ID

```http
PUT /api/enrollments/%20
```

#### Unknown Learner

```http
PUT /api/enrollments/Z
```

#### Unsupported HTTP Method

```http
POST /api/enrollments/A
```

#### Attempt to Override Eligibility

```http
PUT /api/enrollments/X?eligible=true
```

#### Unexpected Request Body

```http
PUT /api/enrollments/A
```

```json
{
  "eligible": true
}
```

The application rejects client-provided eligibility information to maintain the integrity of prerequisite validation.

---

## 8. Prerequisite and FIFO Promotion Test Scenarios

These scenarios are verified at the service level using JUnit because prerequisite updates are intentionally excluded from public APIs.

| Test ID | Scenario | Expected Behavior |
|---------|----------|-------------------|
| TC-35 | First waitlisted learner is eligible | Promote the first learner |
| TC-36 | First waitlisted learner becomes ineligible | Skip the learner and promote the next eligible learner |
| TC-37 | Multiple ineligible learners at the front | Skip candidates until an eligible learner is found |
| TC-38 | All waitlisted learners are ineligible | Remove ineligible entries and leave the seat available |
| TC-39 | Eligibility restored before promotion | Preserve the original waitlist position |
| TC-40 | Previously skipped learner becomes eligible | Allow a new enrollment request |
| TC-41 | Previously skipped learner rejoins a full course | Add the learner to the end of the waitlist |
| TC-42 | Enrolled learner becomes ineligible | Preserve existing enrollment |
| TC-43 | Duplicate request after eligibility revocation | Preserve existing waitlist position |
| TC-44 | Empty waitlist during drop | Release the seat without promotion |

### Example Promotion Scenario

Initial state:

- Capacity: 2
- Enrolled learners: A, B
- Waitlisted learners: C, D

The prerequisite status of learner C is revoked internally.

```java
course.updatePrerequisite("C", false);
```

Learner A drops the course.

```java
course.drop("A");
```

Expected response:

```json
{
  "outcome": "DROPPED",
  "promoted": "D",
  "skipped": ["C"]
}
```

Expected final state:

```json
{
  "capacity": 2,
  "seatsAvailable": 0,
  "enrolled": ["B", "D"],
  "waitlist": []
}
```

This verifies that FIFO ordering is maintained among eligible learners.

---

## 9. Concurrency Test Scenarios

The application uses synchronized service operations to protect shared mutable state.

Enrollment, dropping, prerequisite updates and waitlist promotion use the same service instance lock.

| Test ID | Scenario | Expected Behavior |
|---------|----------|-------------------|
| TC-45 | Multiple simultaneous enrollment requests | Enrollment never exceeds capacity |
| TC-46 | Concurrent duplicate enrollment | Only one membership per learner |
| TC-47 | Concurrent duplicate waitlist requests | Only one waitlist entry per learner |
| TC-48 | Multiple simultaneous drops for the same learner | Only one successful drop |
| TC-49 | Concurrent drops with waiting learners | A released seat triggers at most one promotion |
| TC-50 | Concurrent HTTP enrollment requests | Consistent enrollment and waitlist state |
| TC-51 | Enrollment competing with drop and promotion | Existing eligible waitlisted learners retain priority |

The automated concurrency suite includes:

- 50 competing enrollment test runs.
- 50 competing duplicate-drop test runs.
- Eight concurrent workers per service-level concurrency run.
- Concurrent HTTP enrollment testing.

FIFO ordering is determined by successful insertion into the waitlist. Simultaneous requests are processed according to lock acquisition order.

---

## 10. Security and Data Integrity Test Scenarios

| Test ID | Scenario | Expected Behavior |
|---------|----------|-------------------|
| TC-52 | Zero course capacity | IllegalArgumentException |
| TC-53 | Negative course capacity | IllegalArgumentException |
| TC-54 | Null prerequisite roster | IllegalArgumentException |
| TC-55 | Invalid learner ID in roster | IllegalArgumentException |
| TC-56 | Null prerequisite status | IllegalArgumentException |
| TC-57 | Unknown learner prerequisite update | IllegalArgumentException |
| TC-58 | External modification of input roster | Internal roster remains unchanged |
| TC-59 | Modification of returned enrollment snapshot | UnsupportedOperationException |
| TC-60 | Modification of returned waitlist snapshot | UnsupportedOperationException |
| TC-61 | Foreign request origin | HTTP 403 |
| TC-62 | Invalid Host header | HTTP 403 |
| TC-63 | Request path exceeding 1,024 characters | HTTP 414 |
| TC-64 | Unexpected query parameters | HTTP 400 |
| TC-65 | Response caching validation | Cache-Control: no-store |
| TC-66 | Content type protection | X-Content-Type-Options: nosniff |
| TC-67 | Cross-origin resource protection | Cross-Origin-Resource-Policy: same-origin |

---

## 11. Running Automated Tests

The application uses JUnit 5 and Maven Surefire for automated testing.

The application server does not need to be started manually before executing the JUnit tests.

### Run All Tests

```bash
mvn clean test
```

### Run Service-Level Tests

```bash
mvn "-Dtest=CourseWaitlistTest" test
```

### Run API Integration Tests

```bash
mvn "-Dtest=WaitlistApiTest" test
```

### Run a Specific Test Method

```bash
mvn "-Dtest=CourseWaitlistTest#fifo" test
```

### Run Concurrency Tests

```bash
mvn "-Dtest=CourseWaitlistTest#concurrentEnrollment" test
```

```bash
mvn "-Dtest=CourseWaitlistTest#concurrentDrops" test
```

### Run Tests and Generate the Executable JAR

```bash
mvn -C clean verify
```

### Test Report Location

Maven generates test execution reports under:

```text
target/surefire-reports/
```

The generated reports contain test execution details, failures, errors and execution duration.

---

## 12. Automated Test Coverage

### Service-Level Tests

| Test Method | Responsibility |
|-------------|----------------|
| enrollment | Capacity, enrollment and duplicate handling |
| fifo | FIFO promotion, repeated drops and re-enrollment |
| eligibility | Prerequisite validation and eligibility changes |
| exhaustedQueue | Promotion when all waiting learners are ineligible |
| invalidRequests | Invalid configuration and request validation |
| isolation | Defensive copying and immutable snapshots |
| concurrentEnrollment | Concurrent enrollment and capacity protection |
| concurrentDrops | Concurrent duplicate-drop protection |

### API Integration Tests

| Test Method | Responsibility |
|-------------|----------------|
| fillsAndPreservesFifoOnRetries | Enrollment, duplicates and FIFO promotion |
| rechecksPrerequisites | Eligibility revalidation during promotion |
| rejectsMalformedAndUnknownIdsWithoutMutation | Invalid requests and state preservation |
| blocksOverridesAndUnsupportedRoutes | Invalid routes, methods and eligibility overrides |
| oneSeatUnderConcurrentHttpRequests | Concurrent HTTP requests |
| rejectsForeignOriginWithoutEnrolling | Origin validation |
| limitsPathsAndProtectsResponses | Request limits and response security headers |

---

## 13. Test Execution Summary

The following results were recorded during the automated verification of the implementation.

| Test Category | Result |
|---------------|--------|
| Maven build | Passed |
| Service-level JUnit tests | 8/8 passed |
| API integration JUnit tests | 7/7 passed |
| Total JUnit tests | 15/15 passed |
| Test failures | 0 |
| Test errors | 0 |
| Skipped tests | 0 |
| Postman collection requests replayed through HTTP client | 14/14 passed |
| Concurrent enrollment iterations | 50/50 passed |
| Concurrent duplicate-drop iterations | 50/50 passed |

### Verification Environment

| Component | Version |
|-----------|---------|
| Java target | 17 |
| Execution runtime | OpenJDK 21.0.13.1 |
| Maven | 3.9.9 |
| JUnit Jupiter | 5.14.5 |

The scenario catalogue contains 67 individual functional, validation, concurrency and security checks. Multiple scenarios are grouped within individual automated test methods.

The catalogue also includes additional recommended regression scenarios. A separate automated assertion has not been implemented for every individual scenario. The execution summary above reflects the tests actually executed.

---

## 14. Acceptance Criteria Traceability

| Assessment Requirement | Relevant Test Scenarios |
|------------------------|-------------------------|
| Enrollment with available capacity | TC-01 to TC-04 |
| Waitlisting when capacity is full | TC-05 to TC-07 |
| Duplicate enrollment prevention | TC-03, TC-07 |
| FIFO promotion | TC-12 to TC-16, TC-35 to TC-44 |
| Prerequisite validation | TC-08, TC-18, TC-35 to TC-44 |
| Invalid requests and repeated drops | TC-09 to TC-13, TC-21 to TC-34 |
| Concurrent request handling | TC-45 to TC-51 |
| Configuration and data integrity | TC-52 to TC-60 |
| HTTP security validation | TC-61 to TC-67 |
| AI-assisted development and verification | AI_USE_RECORD.md |

---

## 15. Business Rules and Invariants

The following conditions must remain true after every completed service operation.

1. The enrolled learner count must never exceed course capacity.
2. A learner must never appear more than once in the enrollment collection.
3. A learner must never appear more than once in the waitlist.
4. A learner must never exist in both enrollment and waitlist collections.
5. Available seats must equal capacity minus the enrolled learner count.
6. An ineligible learner must never receive a new enrollment or promotion.
7. The earliest eligible waitlisted learner must receive the next available seat.
8. Invalid requests must leave existing enrollment and waitlist state unchanged.
9. Duplicate requests must not change an existing learner's queue position.
10. A successful drop must trigger at most one promotion.
11. A completed operation must not leave an available seat while learners remain waitlisted.

---

## 16. Known Limitations and Future Considerations

- Application data is maintained in memory and is lost on restart.
- The implementation supports a single course offering.
- Prerequisite information is maintained through a trusted in-memory roster.
- Authentication and authorization are outside the current assessment scope.
- Synchronization provides thread safety within a single application instance.
- Multiple application instances would require shared persistence and transactional coordination.
- A large number of consecutive ineligible learners could increase promotion processing time.
- The current implementation is intended for local evaluation using synthetic learner data.
- Runtime compatibility was verified on Java 21 with Java 17 as the compilation target.

These limitations are intentional design trade-offs aligned with the bounded scope of the assessment.

---

## 17. Additional Documentation

| Document                                   | Purpose |
|--------------------------------------------|---------|
| DESIGN.md                                  | Architecture, design patterns, principles and API flows |
| [DESIGN_RATIONALE.md](waitlist/DESIGN_RATIONALE.md) | Technology selection, architectural decisions, design patterns, principles, UML diagrams, data structures, complexity analysis and engineering trade-offs |
| AI_USE_RECORD.md                           | AI prompts, contribution details and verification decisions |
| VERIFICATION.md                            | Test execution evidence and verification methodology |
| SECURITY.md                                | Security considerations and dependency review |
| Waitlist.postman_collection.json           | API requests and automated response assertions |
| test-results.txt                           | Recorded Maven test execution results |
| osv-results.json                           | Dependency vulnerability scan results |