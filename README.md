# Course Waitlist

This Java 17 Maven application manages one course. Eligible learners take available seats or join a first-in, first-out (FIFO) waitlist. When someone drops, the service checks prerequisites again and promotes the first eligible learner.

**Start with an empty roster.** Register a learner before enrolling them. Only `GET /api/course` is public. POST, PUT, PATCH and DELETE all require the same admin token.

[Start the application](#2-start-the-application) · [Postman setup](#4-postman-setup) · [API walkthrough](#5-api-walkthrough) · [Run tests](#11-running-automated-tests)

## 1. Prerequisites

Use JDK 17 or later and Maven 3.9 or later. IntelliJ IDEA and Postman are optional. Check that Maven uses the expected JDK.

```shell
java -version
javac -version
mvn -version
```

The repository contains this README at the top level. The Maven project is in [waitlist](waitlist/pom.xml). Run Maven and Java commands from the directory containing `pom.xml`.

## 2. Start the application

### Build with Maven

From the repository root, run the following commands. Skip the first line if you are already in the Maven directory.

```powershell
cd waitlist
mvn clean verify
```

This runs the tests and builds `target/course-waitlist.jar`. Use the freshly built JAR so your controller changes take effect. The tests supply their own credentials.

### Create a local admin token in Windows PowerShell

Run these two lines once. They generate a 64-character token, set it in the current shell and copy it to the clipboard without printing it.

```powershell
$bytes = New-Object byte[] 32; $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create(); try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
$env:WAITLIST_ADMIN_TOKEN = [BitConverter]::ToString($bytes).Replace('-', ''); $env:WAITLIST_ADMIN_TOKEN | Set-Clipboard
```

Paste the same value into your local Postman variable. Keep the token out of source control, shared collections and screenshots. A valid token contains 32–128 letters, digits, underscores or hyphens. No properties file is required.

### Run the executable JAR

Use the same PowerShell window so Java inherits the environment variable.

```powershell
java -jar target/course-waitlist.jar
```

When startup succeeds, the console shows the following message.

```text
Listening at http://127.0.0.1:8080/api/course
```

To run with three seats on port 9090 instead, stop the first process and run this command. Change the Postman base URL to match.

```powershell
java "-Dwaitlist.capacity=3" -jar target/course-waitlist.jar 9090
```

### Run with IntelliJ IDEA

1. Open `waitlist/pom.xml` as a Maven project and select JDK 17 or later.
2. Open `WaitlistApplication.java` and create an Application run configuration for `org.example.waitlist.WaitlistApplication`.
3. In **Run → Edit Configurations**, select **WaitlistApplication**. Under **Environment variables**, add the name `WAITLIST_ADMIN_TOKEN` and paste the raw token into **Value**.
4. Leave **Program arguments** empty for port 8080. The only optional argument is a numeric port.
5. Choose **Apply → OK** and run the application. Restart it whenever you change the token.

Stop the process with **Ctrl+C** or IntelliJ's **Stop** button. **Restarting deletes all learners, prerequisite records, enrollments and waitlist entries.**

## 3. Initial application configuration

| Setting | Default |
|---|---|
| Address | `http://127.0.0.1:8080` (local access only) |
| Capacity | 2 seats, configurable with `-Dwaitlist.capacity` |
| Storage | In memory, one course per process |
| Learners, enrollments and waitlist | Empty |
| Promotion | Automatic, in FIFO order among eligible learners |

Learner IDs are case-sensitive and contain 1–64 characters. Use letters A–Z or a–z, digits, underscores or hyphens. A period is also allowed after the first character. IDs such as `A` and `John` are examples that must be registered first.

### Request flow

`CourseController` checks the local request and authenticates non-GET requests before routing them. `RosterController` parses registration and prerequisite JSON. `CourseWaitlist` serializes changes to the course so that dropping and promoting happen in one operation. `Result` describes one action. `Snapshot` captures course state for GET. Maven manages dependencies, runs JUnit and packages the executable JAR.

## 4. Postman setup

| Method | Path | Bearer token | Body |
|---|---|---|---|
| GET | `/api/course` | No | None |
| POST | `/api/learners` | Yes | Learner ID and prerequisite status |
| PATCH | `/api/learners/{learnerId}/prerequisite` | Yes | Prerequisite status |
| PUT | `/api/enrollments/{learnerId}` | Yes | None |
| DELETE | `/api/enrollments/{learnerId}` | Yes | None |

### Run the collection

1. Start a fresh application with the default two seats.
2. Import the updated [Waitlist.postman_collection.json](waitlist/Waitlist.postman_collection.json) in Postman Desktop. The updated collection has 29 requests.
3. Set `baseUrl` to `http://127.0.0.1:8080`. Set the local value of `adminToken` to the raw value of `WAITLIST_ADMIN_TOKEN`.
4. Run the collection in order. It supplies its own headers. Requests 9 and 22 deliberately omit the token and should return 401. Leave those requests unchanged.
5. Restart before repeating the full collection or starting the manual walkthrough.

### Create requests manually

Choose **Authorization → Bearer Token** and paste only the raw token for each write. Alternatively, set one header manually as shown below. Using both methods can create duplicate headers.

```http
Authorization: Bearer {{adminToken}}
```

For POST and PATCH, choose **Body → raw → JSON** with `Content-Type: application/json`. Send a JSON boolean such as `true`, without quotes. For GET, PUT and DELETE choose **Body → none**. Omit query parameters on all requests.

### Troubleshooting

| Symptom | What to check |
|---|---|
| Startup says `Set WAITLIST_ADMIN_TOKEN` | Set the variable in the process that launches Java. An already open IntelliJ instance does not inherit changes made in PowerShell. |
| `NumberFormatException` during startup | Remove the token from **Program arguments**. Only the port belongs there. |
| 401 `ADMIN_TOKEN_REQUIRED` | Verify that one Authorization header is sent, with exactly one `Bearer ` prefix and the same token the running server received. |
| 404 `UNKNOWN_LEARNER` | Register the ID first and match its case. Repeat registration after a restart. |
| 409 `LEARNER_ALREADY_EXISTS` | Use PATCH to change eligibility for an existing learner. |
| 415 `JSON_REQUIRED` | Select JSON for the body and check the Content-Type header. |
| 400 `INVALID_ROSTER_REQUEST` | Check required fields, field names and boolean types. |
| 413 `BODY_TOO_LARGE` | Keep the POST or PATCH body within 4,096 bytes. |

## 5. API walkthrough

Use a fresh server with two seats. Each step builds on the previous one. Send the token for every write.

### 5.1 Check available seats

```http
GET http://127.0.0.1:8080/api/course
```

Expect HTTP 200 and an empty course.

```json
{"capacity":2,"seatsAvailable":2,"enrolled":[],"waitlist":[]}
```

### 5.2 Register learners

```http
POST http://127.0.0.1:8080/api/learners
```

```json
{"learnerId":"John","prerequisiteCompleted":true}
```

Expect HTTP 201 with `LEARNER_REGISTERED`. Send three more POST requests to the same URL, each with its own body.

```json
{"learnerId":"Manish","prerequisiteCompleted":true}
```

```json
{"learnerId":"Rahul","prerequisiteCompleted":true}
```

```json
{"learnerId":"David","prerequisiteCompleted":false}
```

Registration records eligibility. A separate PUT requests a seat.

### 5.3 Fill both seats and join the waitlist

Send the following PUT requests in order with empty bodies.

| URL | HTTP | Outcome |
|---|---|---|
| `http://127.0.0.1:8080/api/enrollments/John` | 201 | `ENROLLED` |
| `http://127.0.0.1:8080/api/enrollments/Manish` | 201 | `ENROLLED` |
| `http://127.0.0.1:8080/api/enrollments/Rahul` | 201 | `WAITLISTED` |
| `http://127.0.0.1:8080/api/enrollments/David` | 422 | `PREREQUISITE_NOT_MET` |

Rahul's response shows that no promotion occurred.

```json
{"outcome":"WAITLISTED","promoted":null,"skipped":[]}
```

### 5.4 Update a prerequisite

```http
PATCH http://127.0.0.1:8080/api/learners/David/prerequisite
```

```json
{"prerequisiteCompleted":true}
```

Expect HTTP 200 with `PREREQUISITE_UPDATED`. Send the following request again. David now joins the queue behind Rahul with HTTP 201 and `WAITLISTED`.

```http
PUT http://127.0.0.1:8080/api/enrollments/David
```

### 5.5 Drop an enrolled learner

```http
DELETE http://127.0.0.1:8080/api/enrollments/John
```

Expect HTTP 200. Rahul receives John's seat.

```json
{"outcome":"DROPPED","promoted":"Rahul","skipped":[]}
```

### 5.6 Verify the final state

```http
GET http://127.0.0.1:8080/api/course
```

```json
{"capacity":2,"seatsAvailable":0,"enrolled":["Manish","Rahul"],"waitlist":["David"]}
```

The response sorts enrolled IDs alphabetically and preserves queue order for waitlisted IDs.

---

## 6. Functional Test Scenarios

Run this manual sequence separately from the Postman collection. Start with the default capacity of two. Use POST as shown in section 5.2 to register A, B, C and D with `prerequisiteCompleted` set to `true` and X with it set to `false`. Leave Z unregistered. Supply the bearer token for every write.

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

Repeat the registration setup from section 6 after TC-20. Include a valid token for non-GET validation tests so authentication succeeds first. Each rejected request must preserve the existing enrollment count, course capacity and waitlist order.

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

Only POST and PATCH can set prerequisite status. An enrollment PUT cannot override it.

---

## 8. Prerequisite and FIFO Promotion Test Scenarios

Test these rules through the service or use authenticated PATCH requests to change eligibility before a drop.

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

Prepare this initial state.


- Capacity: 2
- Enrolled learners: A, B
- Waitlisted learners: C, D

To revoke C’s prerequisite, send an authenticated PATCH to `/api/learners/C/prerequisite` with `{"prerequisiteCompleted":false}`. The equivalent service call is shown below.

```java
course.updatePrerequisite("C", false);
```

Send an authenticated DELETE to `/api/enrollments/A` to drop A. The service executes the following operation.

```java
course.drop("A");
```

The expected response is shown below.

```json
{
  "outcome": "DROPPED",
  "promoted": "D",
  "skipped": ["C"]
}
```

The final course state should match this snapshot.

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

The automated concurrency suite covers the following cases.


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
| TC-57 | Unknown learner prerequisite update | UNKNOWN_LEARNER (HTTP 404) |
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

### Run roster and application tests

```shell
mvn "-Dtest=RosterApiTest,WaitlistApplicationTest" test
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

Maven writes test execution reports to the following directory.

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

### Registration and authentication tests

`WaitlistApplicationTest` checks the empty roster, capacity, invalid IDs, duplicate registration and concurrent registration. `RosterApiTest` covers protected writes, malformed payloads, skipped promotions and the absence of enrollment or promotion changes after unauthorized requests.

## 13. Test Execution Summary

These results apply to the updated controllers, tests and 29-request collection. The collection was replayed with an HTTP client against the built JAR.

| Test Category | Result |
|---------------|--------|
| Maven build | Passed |
| Service-level JUnit tests | 8/8 passed |
| Waitlist API integration tests | 7/7 passed |
| Roster API integration tests | 5/5 passed |
| Application tests | 4/4 passed |
| Total JUnit tests | 24/24 passed |
| Test failures | 0 |
| Test errors | 0 |
| Skipped tests | 0 |
| Postman collection requests replayed through HTTP client | 29/29 passed |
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
| AI-assisted development and verification | [AI_USE_RECORD.md](waitlist/AI_USE_RECORD.md) |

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
- One shared admin token grants write access for all learners. The application has no individual accounts or per-learner permissions. The public course view exposes enrolled and waitlisted IDs to local clients.
- Synchronization provides thread safety within a single application instance.
- Multiple application instances would require shared persistence and transactional coordination.
- A large number of consecutive ineligible learners could increase promotion processing time.
- The current implementation is intended for local evaluation using synthetic learner data.
- Runtime compatibility was verified on Java 21 with Java 17 as the compilation target.

These limitations are intentional design trade-offs aligned with the bounded scope of the assessment.

---

## 17. Additional Documentation

Earlier design and verification records may describe the original static roster. Use sections 2–5 for the current API and section 13 for the updated test results.

| Document                                   | Purpose |
|--------------------------------------------|---------|
| [DESIGN.md](waitlist/DESIGN.md)                                  | Architecture, design patterns, principles and API flows |
| [DESIGN_RATIONALE.md](waitlist/DESIGN_RATIONALE.md) | Technology selection, architectural decisions, design patterns, principles, UML diagrams, data structures, complexity analysis and engineering trade-offs |
| [AI_USE_RECORD.md](waitlist/AI_USE_RECORD.md)                           | AI prompts, contribution details and verification decisions |
| [VERIFICATION.md](waitlist/VERIFICATION.md)                            | Test execution evidence and verification methodology |
| [SECURITY.md](waitlist/SECURITY.md)                                | Security considerations and dependency review |
| [Waitlist.postman_collection.json](waitlist/Waitlist.postman_collection.json)           | API requests and automated response assertions |
| test-results.txt                           | Recorded Maven test execution results |
| osv-results.json                           | Dependency vulnerability scan results |
