# Course Waitlist – Design Rationale

## Table of Contents

1. [Introduction](#1-introduction)
2. [Understanding the Requirements](#2-understanding-the-requirements)
3. [Technology Stack](#3-technology-stack)
4. [Why Java 17?](#4-why-java-17)
5. [Why Maven?](#5-why-maven)
6. [Why Plain Java Instead of Spring Boot?](#6-why-plain-java-instead-of-spring-boot)
7. [Why In-Memory Storage?](#7-why-in-memory-storage)
8. [Application Architecture](#8-application-architecture)
9. [Design Patterns](#9-design-patterns)
10. [Design Principles](#10-design-principles)
11. [Data Structure Selection](#11-data-structure-selection)
12. [API Design](#12-api-design)
13. [UML Diagrams](#13-uml-diagrams)
14. [Business Rules and Assumptions](#14-business-rules-and-assumptions)
15. [Concurrency and Thread Safety](#15-concurrency-and-thread-safety)
16. [Exception Handling and Validation](#16-exception-handling-and-validation)
17. [Security Considerations](#17-security-considerations)
18. [Time and Space Complexity](#18-time-and-space-complexity)
19. [Testing Strategy](#19-testing-strategy)
20. [Alternative Approaches Considered](#20-alternative-approaches-considered)
21. [Limitations and Future Enhancements](#21-limitations-and-future-enhancements)
22. [Conclusion](#22-conclusion)

---

## 1. Introduction

The Course Waitlist application is a lightweight, thread-safe Java application designed to manage enrollment, course capacity, prerequisite validation, learner dropping and automatic FIFO waitlist promotion for a single course offering.

The primary objective of this implementation is to demonstrate:

- Correct implementation of business requirements.
- Clean and maintainable code.
- Appropriate selection of data structures.
- Separation of responsibilities.
- Thread-safe execution.
- Consistent API behavior.
- Automated testing.
- Appropriate use of AI-assisted development.
- Minimal and justified technical dependencies.

The implementation prioritizes correctness, simplicity, readability and maintainability while remaining aligned with the assessment scope.

---

## 2. Understanding the Requirements

The assessment requires the implementation of a bounded course registration feature.

### Functional Requirements

- Enroll an eligible learner when capacity is available.
- Prevent duplicate enrollment.
- Add eligible learners to a waitlist when capacity is full.
- Maintain FIFO ordering within the waitlist.
- Allow enrolled learners to drop the course.
- Automatically promote the earliest eligible waitlisted learner.
- Validate prerequisites during enrollment and promotion.
- Handle invalid requests without corrupting application state.
- Prevent duplicate waitlist entries.
- Provide consistent and understandable responses.

### Non-Functional Requirements

- Maintainability.
- Readability.
- Testability.
- Thread safety.
- Data consistency.
- Predictable behavior.
- Minimal infrastructure.
- Clear documentation.

### Scope Boundaries

The following features are intentionally excluded from the implementation.

- Frontend development.
- Multiple course offerings.
- Course catalog management.
- Payment processing.
- Authentication and identity integrations.
- External database integration.
- Distributed transaction management.
- Configurable business rule engines.
- Production deployment infrastructure.

These decisions keep the implementation focused on the requested business functionality.

---

## 3. Technology Stack

| Technology | Purpose | Reason for Selection |
|------------|---------|----------------------|
| Java 17 | Programming language | Strong typing, records, collections and concurrency support |
| Apache Maven | Build automation | Standardized project structure and dependency management |
| JDK HttpServer | HTTP communication | Lightweight HTTP server provided by the JDK |
| JUnit 5 | Automated testing | Unit and integration testing |
| Maven Surefire | Test execution | Automated execution of JUnit tests |
| Maven JAR Plugin | Application packaging | Executable JAR generation |
| Postman | API testing | Functional validation and request assertions |
| Java Collections | In-memory storage | Efficient enrollment and waitlist management |
| Mermaid | UML and architecture diagrams | Version-controlled documentation |

The application has no third-party runtime dependencies.

JUnit and its associated dependencies are restricted to the test scope.

---

## 4. Why Java 17?

Java 17 was selected as the compilation target because it provides the language features required to implement the assessment without introducing additional frameworks.

### 4.1 Strong Typing

Java provides compile-time type checking, which helps identify invalid operations during development.

For example, enrollment outcomes are represented using an enum.

```java
public enum Outcome {
    ENROLLED,
    WAITLISTED,
    ALREADY_ENROLLED,
    ALREADY_WAITLISTED,
    PREREQUISITE_NOT_MET,
    INVALID_LEARNER,
    UNKNOWN_LEARNER,
    DROPPED,
    NOT_ENROLLED
}
```

Using enums provides:

- Consistent business outcomes.
- Compile-time validation.
- Reduced usage of hardcoded status strings.
- Easier maintenance.
- Predictable API response mapping.

### 4.2 Java Records

Java records are used to represent response models.

```java
public record Result(
    Outcome outcome,
    String promoted,
    List<String> skipped
) {
    public Result {
        skipped = List.copyOf(skipped);
    }
}
```

Records reduce boilerplate and provide a concise representation of data.

Defensive copying of collections ensures that callers cannot modify returned collection contents.

### 4.3 Java Collections Framework

Java provides built-in data structures suitable for the business requirements.

- HashSet
- LinkedHashSet
- HashMap
- ArrayList

These collections support efficient membership validation, duplicate prevention and FIFO ordering.

### 4.4 Built-in Concurrency Support

Java provides synchronization mechanisms that allow multiple requests to access shared application state safely.

The application uses synchronized service methods to maintain consistency across enrollment, dropping and promotion operations.

### 4.5 Portability

The application can run on systems with a compatible Java runtime.

It can be executed using an executable JAR without requiring an external application server.

The project targets Java 17 and was verified using OpenJDK 21.

---

## 5. Why Maven?

Apache Maven was selected to provide a standardized build lifecycle, dependency management and automated testing process.

Maven is a build automation tool. It is independent of the application framework selection.

### 5.1 Standardized Project Structure

The application follows Maven's conventional directory structure.

```text
course-waitlist/
├── pom.xml
├── README.md
├── DESIGN.md
├── DESIGN_RATIONALE.md
├── AI_USE_RECORD.md
├── SECURITY.md
├── VERIFICATION.md
├── Waitlist.postman_collection.json
├── dist/
│   └── course-waitlist.jar
└── src/
    ├── main/
    │   └── java/
    │       └── org/example/waitlist/
    │           ├── WaitlistApplication.java
    │           ├── http/
    │           │   ├── WaitlistApi.java
    │           │   ├── CourseController.java
    │           │   └── JsonResponse.java
    │           ├── service/
    │           │   ├── CourseWaitlist.java
    │           │   └── LearnerRoster.java
    │           └── model/
    │               ├── Outcome.java
    │               ├── Result.java
    │               └── Snapshot.java
    └── test/
        └── java/
            └── org/example/waitlist/
                ├── CourseWaitlistTest.java
                └── WaitlistApiTest.java
```

This structure provides clear separation between application code, tests, configuration and documentation.

### 5.2 Dependency Management

The `pom.xml` file centrally manages:

- Java compilation target.
- Testing dependencies.
- Maven plugin versions.
- Application packaging.
- Application entry point.

Explicit dependency and plugin versions help make builds more predictable.

### 5.3 Build Lifecycle

| Command | Purpose |
|---------|---------|
| `mvn clean` | Removes previous build artifacts |
| `mvn compile` | Compiles application source code |
| `mvn test` | Executes automated tests |
| `mvn package` | Generates the executable JAR |
| `mvn verify` | Runs the build through the verification phase |
| `mvn clean verify` | Performs a clean build and verification |

The complete application can be built and tested using a single command.

```bash
mvn clean verify
```

### 5.4 Maven vs Gradle

| Comparison | Maven | Gradle |
|------------|-------|--------|
| Configuration | XML | Kotlin or Groovy DSL |
| Build lifecycle | Standardized phases | Task-based configuration |
| Customization | Plugin-based | Highly flexible |
| Project conventions | Well-defined | Configurable |
| Suitability for this assessment | High | High |

Both build tools are suitable for this application.

Maven was selected because its conventional project layout and declarative configuration are sufficient for the required build process.

The application does not require complex custom build logic.

---

## 6. Why Plain Java Instead of Spring Boot?

Spring Boot is a suitable framework for developing production-grade REST applications.

However, the assessment focuses on implementing a bounded business feature for a single course offering.

The application requires:

- Three HTTP endpoints.
- In-memory state management.
- Basic request validation.
- FIFO promotion.
- Thread-safe execution.
- Automated tests.

These requirements can be addressed using the Java standard library.

### Comparison

| Feature | Plain Java | Spring Boot |
|---------|------------|-------------|
| Application startup | Explicit | Framework-managed |
| HTTP server | JDK HttpServer | Embedded server |
| Dependency injection | Constructor-based | Spring container |
| Request validation | Explicit validation | Bean Validation and custom validation |
| JSON serialization | Explicit implementation | Framework-supported |
| Runtime dependencies | None beyond JDK in this implementation | Multiple framework dependencies |
| Configuration | Minimal | Convention and configuration-based |
| Testing | JUnit | JUnit and Spring testing support |
| Database integration | Manual | Extensive framework support |
| Assessment suitability | Suitable | Suitable but additional infrastructure |

### Reasons for Selecting Plain Java

1. Keeps the business logic visible and understandable.
2. Reduces framework-specific configuration.
3. Avoids unnecessary runtime dependencies.
4. Demonstrates core Java and object-oriented programming concepts.
5. Allows direct testing of business logic.
6. Simplifies application startup.
7. Keeps the implementation within the assessment scope.

### Trade-offs

Using plain Java requires explicit implementation of:

- HTTP routing.
- Request validation.
- JSON response formatting.
- HTTP status mapping.
- Server lifecycle management.
- Resource limits.

Spring Boot would become a stronger option if future requirements introduced complex request models, authentication, database transactions, centralized exception handling or a larger number of endpoints.

---

## 7. Why In-Memory Storage?

The assessment explicitly permits in-memory storage when no starter project is supplied.

The current implementation requires temporary state management for a single course offering.

### Advantages

- No external database installation.
- No database connection configuration.
- No schema migrations.
- Fast access to enrollment information.
- Simple automated test setup.
- Reduced infrastructure requirements.
- Easy application execution.

### Data Storage Strategy

| Business Data | Storage |
|---------------|---------|
| Enrolled learners | HashSet |
| Waitlisted learners | LinkedHashSet |
| Learner prerequisites | HashMap |
| Skipped learners | ArrayList |
| Course capacity | Final integer |

### Data Lifecycle

Application data remains available throughout the lifetime of the running application.

| Action | Data Retained |
|--------|---------------|
| Multiple API requests | Yes |
| Closing Postman | Yes |
| Refreshing the browser | Yes |
| Stopping the application | No |
| Restarting the application | No |
| Restarting the system | No |

### Limitations

- Data is lost when the application stops.
- Multiple application instances cannot share state.
- Application capacity is limited by available memory.
- Historical enrollment information is not persisted.

A persistent database would be appropriate if durable storage or multi-instance deployment became a requirement.

---

## 8. Application Architecture

The application follows a lightweight layered architecture.

Each layer has a clearly defined responsibility.

### 8.1 High-Level Architecture

```mermaid
flowchart TD
    A[Client / Postman] --> B[WaitlistApi]
    B --> C[CourseController]
    C --> D[CourseWaitlist]
    D --> E[LearnerRoster]
    D --> F[Enrolled Learners]
    D --> G[FIFO Waitlist]
    D --> H[Result / Snapshot]
    H --> C
    C --> I[JsonResponse]
    I --> A
```

### 8.2 Application Layer

#### WaitlistApplication.java

Responsible for:

- Application initialization.
- Configuring course capacity.
- Initializing learner prerequisites.
- Configuring server resource limits.
- Creating the service instance.
- Starting the HTTP server.
- Registering the shutdown hook.

### 8.3 HTTP Layer

#### WaitlistApi.java

Responsible for:

- HTTP server initialization.
- Port configuration.
- Thread pool management.
- Request handler registration.
- Application shutdown.

#### CourseController.java

Responsible for:

- Request routing.
- HTTP method validation.
- Request validation.
- Extracting learner IDs.
- Calling business service methods.
- Delegating response generation.

#### JsonResponse.java

Responsible for:

- HTTP status code mapping.
- JSON response generation.
- JSON string escaping.
- Response headers.
- Response encoding.

### 8.4 Service Layer

#### CourseWaitlist.java

Responsible for:

- Enrollment.
- Duplicate enrollment prevention.
- Capacity management.
- Waitlist management.
- Dropping enrolled learners.
- Automatic FIFO promotion.
- Thread safety.
- Course state snapshots.

#### LearnerRoster.java

Responsible for:

- Learner ID validation.
- Learner existence validation.
- Prerequisite verification.
- Trusted prerequisite updates.

### 8.5 Model Layer

#### Outcome.java

Represents the possible business operation outcomes.

#### Result.java

Represents the result of an enrollment or drop operation.

#### Snapshot.java

Represents the current course capacity, enrolled learners, available seats and waitlist.

---

## 9. Design Patterns

The implementation uses lightweight design patterns that support the required functionality.

### 9.1 Front Controller Pattern

**Implemented in:** `CourseController.java`

A single HTTP request handler processes incoming requests and delegates operations to the appropriate service methods.

```mermaid
flowchart TD
    A[Incoming HTTP Request] --> B[CourseController]
    B --> C[PUT - Enrollment]
    B --> D[DELETE - Drop]
    B --> E[GET - Course Details]
    C --> F[CourseWaitlist]
    D --> F
    E --> F
```

#### Benefits

- Centralized request handling.
- Consistent request validation.
- Reduced duplication.
- Consistent HTTP behavior.
- Easier endpoint maintenance.

### 9.2 Service Layer Pattern

**Implemented in:** `CourseWaitlist.java`

The service layer encapsulates business operations independently of the HTTP layer.

Business methods include:

```java
enroll(String learnerId)

drop(String learnerId)

snapshot()

updatePrerequisite(String learnerId, boolean completed)
```

#### Benefits

- Independent business logic testing.
- Clear separation between transport and business logic.
- Reusable business operations.
- Simplified maintenance.
- Framework independence.

The service can be reused by another HTTP framework, command-line application or internal Java component.

### 9.3 Dependency Injection Pattern

**Implemented using:** Constructor Injection

Dependencies are created during application initialization and passed through constructors.

```java
var course = new CourseWaitlist(
    2,
    Map.of(
        "A", true,
        "B", true,
        "C", true,
        "D", true,
        "X", false
    )
);

var api = new WaitlistApi(course, 8080);
```

The controller receives the same course service instance through constructor injection.

#### Benefits

- Explicit dependencies.
- Easier unit testing.
- Shared application state.
- Reduced dependency on global variables.
- No requirement for an external dependency injection framework.

The shared service instance is created through application wiring rather than a Singleton design pattern.

### 9.4 Data Transfer Object Pattern

**Implemented in:**

- `Result.java`
- `Snapshot.java`

DTOs transfer structured information between application components.

```java
public record Result(
    Outcome outcome,
    String promoted,
    List<String> skipped
) {
    public Result {
        skipped = List.copyOf(skipped);
    }
}
```

#### Benefits

- Consistent response representation.
- Reduced exposure of internal application state.
- Clear communication between layers.
- Improved testability.
- Defensive copying of mutable collections.

### 9.5 Monitor Object Pattern

**Implemented in:** `CourseWaitlist.java`

The Monitor Object pattern coordinates concurrent access to shared mutable state.

The service uses Java's synchronized methods.

```java
public synchronized Result enroll(String id)

public synchronized Result drop(String id)

public synchronized Snapshot snapshot()
```

All these operations use the same service instance monitor.

#### Benefits

- Prevents race conditions between service operations.
- Protects course capacity.
- Prevents duplicate membership.
- Ensures atomic drop and promotion.
- Maintains consistent snapshots.

---

## 10. Design Principles

### 10.1 Single Responsibility Principle (SRP)

Each class has a focused responsibility.

| Class | Responsibility |
|-------|----------------|
| WaitlistApplication | Application initialization |
| WaitlistApi | HTTP server lifecycle |
| CourseController | Request handling |
| JsonResponse | Response generation |
| CourseWaitlist | Registration business rules |
| LearnerRoster | Learner and prerequisite validation |
| Outcome | Business outcome representation |
| Result | Operation result representation |
| Snapshot | Course state representation |

For example, changing an HTTP response status does not require modifying the FIFO promotion algorithm.

### 10.2 Separation of Concerns

The application separates:

- Application initialization.
- HTTP communication.
- Business logic.
- Validation.
- Data representation.
- Response formatting.
- Testing.

This separation improves readability and makes individual components easier to maintain.

### 10.3 Encapsulation

Internal collections are private.

```java
private final Set<String> enrolled = new HashSet<>();

private final LinkedHashSet<String> waiting =
        new LinkedHashSet<>();
```

External components cannot directly modify enrollment or waitlist collections.

All changes are performed through controlled service methods.

### 10.4 Immutability

The application uses Java records and defensive collection copies.

```java
enrolled = Set.copyOf(enrolled);
waitlist = List.copyOf(waitlist);
```

This prevents external callers from modifying the internal state through returned collections.

### 10.5 DRY – Don't Repeat Yourself

Common responsibilities are centralized.

Examples include:

- Learner validation through `LearnerRoster`.
- JSON response formatting through `JsonResponse`.
- Business outcomes through `Outcome`.
- Capacity calculations through `Snapshot`.

### 10.6 KISS – Keep It Simple

The implementation avoids unnecessary complexity.

Examples include:

- Using built-in Java collections.
- Using constructor injection.
- Using a single in-memory course service.
- Using a single synchronization mechanism.
- Using a lightweight HTTP server.

### 10.7 YAGNI – You Aren't Gonna Need It

The application implements functionality required by the assessment.

Additional components such as database repositories, distributed locks, message brokers and configurable policy engines are deferred until justified by actual requirements.

### 10.8 Fail-Fast Validation

Invalid inputs are rejected before business state is modified.

Examples include:

- Invalid course capacity.
- Invalid learner IDs.
- Unknown learners.
- Invalid prerequisite configuration.
- Unsupported HTTP methods.
- Unexpected request bodies.

### 10.9 Idempotency

Repeated requests should preserve the expected application state.

Examples:

- Repeating an enrollment request does not consume an additional seat.
- Repeating a waitlist request does not change the queue position.
- Repeating a successful drop does not release another seat.

The HTTP response may differ between the original request and subsequent requests while the resulting state remains unchanged.

---

## 11. Data Structure Selection

### 11.1 HashSet for Enrolled Learners

```java
private final Set<String> enrolled = new HashSet<>();
```

#### Reason for Selection

Enrolled learners must be unique.

HashSet provides:

- Duplicate prevention.
- Efficient membership validation.
- Efficient insertion.
- Efficient removal.

| Operation | Average Complexity |
|-----------|-------------------|
| Add | O(1) |
| Remove | O(1) |
| Contains | O(1) |
| Size | O(1) |

Enrollment order is not required for business processing.

### 11.2 LinkedHashSet for Waitlisted Learners

```java
private final LinkedHashSet<String> waiting =
        new LinkedHashSet<>();
```

The waitlist requires both uniqueness and FIFO ordering.

LinkedHashSet maintains insertion order while preventing duplicates.

#### Comparison of Alternative Data Structures

| Data Structure | FIFO Support | Native Duplicate Prevention | Average Membership Check |
|----------------|--------------|-----------------------------|--------------------------|
| ArrayList | Yes | No | O(n) |
| LinkedList | Yes | No | O(n) |
| ArrayDeque | Yes | No | O(n) |
| HashSet | No guaranteed order | Yes | O(1) |
| LinkedHashSet | Yes, through insertion order | Yes | O(1) |
| PriorityQueue | Priority-based | No | O(n) |

LinkedHashSet satisfies both requirements using a single collection.

Using ArrayDeque with a separate HashSet would also be possible, but both collections would need to remain synchronized during every operation.

### 11.3 HashMap for Learner Prerequisites

```java
private final Map<String, Boolean> prerequisites;
```

The prerequisite roster maintains a mapping between learner IDs and prerequisite completion status.

| Learner ID | Prerequisite Completed |
|------------|------------------------|
| A | true |
| B | true |
| C | true |
| D | true |
| X | false |

HashMap provides efficient lookup and update operations.

### 11.4 ArrayList for Skipped Learners

```java
List<String> skipped = new ArrayList<>();
```

During promotion, ineligible learners are recorded in the order in which they are removed.

ArrayList provides efficient append operations and preserves insertion order.

---

## 12. API Design

The application exposes three resource-oriented HTTP endpoints.

| HTTP Method | Endpoint | Purpose |
|-------------|----------|---------|
| GET | `/api/course` | Retrieve course state |
| PUT | `/api/enrollments/{learnerId}` | Enroll or waitlist a learner |
| DELETE | `/api/enrollments/{learnerId}` | Drop an enrolled learner |

### 12.1 Why PUT for Enrollment?

The learner ID is already known to the client.

The enrollment resource can therefore be identified using a predictable resource URL.

```http
PUT /api/enrollments/A
```

PUT was selected because repeated requests should preserve membership and avoid duplicate records.

| Request | Result |
|---------|--------|
| First request | ENROLLED |
| Second request | ALREADY_ENROLLED |
| Third request | ALREADY_ENROLLED |

The learner occupies only one seat.

### 12.2 Why DELETE for Dropping?

DELETE represents the removal of an existing enrollment.

```http
DELETE /api/enrollments/A
```

A successful deletion releases a seat and triggers automatic waitlist promotion.

Repeated deletion returns a clear conflict response without modifying the course state.

### 12.3 Why GET for Course Details?

GET is used to retrieve the current course state without modifying application data.

```http
GET /api/course
```

Example response:

```json
{
  "capacity": 2,
  "seatsAvailable": 0,
  "enrolled": ["A", "B"],
  "waitlist": ["C", "D"]
}
```

### 12.4 Why Are Request Bodies Not Required?

The current implementation requires only a learner ID to perform enrollment or dropping.

The learner ID is provided through the URL path.

Prerequisite eligibility and course capacity are maintained internally.

Accepting client-provided eligibility information could allow callers to influence business rules that should remain under server control.

### 12.5 HTTP Status Code Design

| HTTP Status | Meaning | Application Usage |
|-------------|---------|-------------------|
| 200 | OK | Successful retrieval, drop or existing membership |
| 201 | Created | New enrollment or waitlist membership |
| 400 | Bad Request | Invalid request format |
| 403 | Forbidden | Rejected local host or origin validation |
| 404 | Not Found | Unknown learner or endpoint |
| 405 | Method Not Allowed | Unsupported HTTP method |
| 409 | Conflict | Learner is not currently enrolled |
| 414 | URI Too Long | Request path exceeds the configured limit |
| 422 | Unprocessable Content | Prerequisite requirement not satisfied |

---

## 13. UML Diagrams

### 13.1 Class Diagram

The following diagram illustrates the primary application classes and their relationships.

```mermaid
classDiagram

    class WaitlistApplication {
        +main(String[] args)
    }

    class WaitlistApi {
        -HttpServer server
        -ExecutorService workers
        +port() int
        +close() void
    }

    class CourseController {
        -CourseWaitlist course
        +handle(HttpExchange exchange)
    }

    class JsonResponse {
        ~sendSnapshot()
        ~sendResult()
        ~error()
        -send()
    }

    class CourseWaitlist {
        -int capacity
        -Set enrolled
        -LinkedHashSet waiting
        -LearnerRoster roster
        +enroll(String id) Result
        +drop(String id) Result
        +snapshot() Snapshot
        +updatePrerequisite(String id, boolean completed)
    }

    class LearnerRoster {
        -Map prerequisites
        ~validate(String id) Outcome
        ~isEligible(String id) boolean
        ~update(String id, boolean completed)
    }

    class Outcome {
        <<enumeration>>
        ENROLLED
        WAITLISTED
        ALREADY_ENROLLED
        ALREADY_WAITLISTED
        PREREQUISITE_NOT_MET
        INVALID_LEARNER
        UNKNOWN_LEARNER
        DROPPED
        NOT_ENROLLED
    }

    class Result {
        <<record>>
        Outcome outcome
        String promoted
        List skipped
    }

    class Snapshot {
        <<record>>
        int capacity
        Set enrolled
        List waitlist
        +seatsAvailable() int
    }

    WaitlistApplication ..> WaitlistApi : creates
    WaitlistApplication ..> CourseWaitlist : creates
    WaitlistApi ..> CourseController : creates
    CourseController --> CourseWaitlist : uses
    CourseController ..> JsonResponse : delegates
    CourseWaitlist *-- LearnerRoster : owns
    CourseWaitlist ..> Result : returns
    CourseWaitlist ..> Snapshot : returns
    Result --> Outcome
    JsonResponse ..> Result
    JsonResponse ..> Snapshot
```

### 13.2 Enrollment Sequence Diagram

```mermaid
sequenceDiagram
    actor Client
    participant Controller as CourseController
    participant Service as CourseWaitlist
    participant Roster as LearnerRoster
    participant Response as JsonResponse

    Client->>Controller: PUT /api/enrollments/A
    Controller->>Controller: Validate HTTP request
    Controller->>Service: enroll(A)

    Service->>Roster: validate(A)
    Roster-->>Service: Validation result

    alt Invalid or unknown learner
        Service-->>Controller: Validation failure
    else Existing membership
        Service-->>Controller: Existing enrollment or waitlist status
    else New learner application
        Service->>Roster: isEligible(A)
        Roster-->>Service: Eligibility status

        alt Prerequisite not met
            Service-->>Controller: PREREQUISITE_NOT_MET
        else Capacity available
            Service->>Service: Add learner to enrolled set
            Service-->>Controller: ENROLLED
        else Course full
            Service->>Service: Append learner to waitlist
            Service-->>Controller: WAITLISTED
        end
    end

    Controller->>Response: sendResult()
    Response-->>Client: HTTP status and JSON response
```

### 13.3 Drop and Promotion Sequence Diagram

Initial state:

- Enrolled learners: A, B
- Waitlisted learners: C, D
- Learner C has become ineligible.

```mermaid
sequenceDiagram
    actor Client
    participant Controller as CourseController
    participant Service as CourseWaitlist
    participant Roster as LearnerRoster
    participant Response as JsonResponse

    Client->>Controller: DELETE /api/enrollments/A
    Controller->>Service: drop(A)

    critical Synchronized drop operation
        Service->>Roster: validate(A)
        Roster-->>Service: Valid learner

        Service->>Service: Remove A from enrollment
        Service->>Service: Remove C from waitlist

        Service->>Roster: isEligible(C)
        Roster-->>Service: false

        Service->>Service: Record C as skipped
        Service->>Service: Remove D from waitlist

        Service->>Roster: isEligible(D)
        Roster-->>Service: true

        Service->>Service: Enroll D
    end

    Service-->>Controller: DROPPED, promoted D, skipped C
    Controller->>Response: sendResult()
    Response-->>Client: 200 OK
```

### 13.4 Enrollment Activity Diagram

```mermaid
flowchart TD
    A([Start]) --> B[Receive enrollment request]
    B --> C{Valid learner ID?}

    C -->|No| D[Return validation error]
    C -->|Yes| E{Already enrolled?}

    E -->|Yes| F[ALREADY_ENROLLED]
    E -->|No| G{Already waitlisted?}

    G -->|Yes| H[ALREADY_WAITLISTED]
    G -->|No| I{Prerequisite completed?}

    I -->|No| J[PREREQUISITE_NOT_MET]
    I -->|Yes| K{Seat available?}

    K -->|Yes| L[Add to enrollment]
    K -->|No| M[Append to waitlist]

    L --> N[ENROLLED]
    M --> O[WAITLISTED]

    D --> P([End])
    F --> P
    H --> P
    J --> P
    N --> P
    O --> P
```

### 13.5 Waitlist Promotion Activity Diagram

```mermaid
flowchart TD
    A([Start]) --> B[Receive drop request]
    B --> C{Valid learner?}

    C -->|No| D[Return validation error]
    C -->|Yes| E{Currently enrolled?}

    E -->|No| F[Return NOT_ENROLLED]
    E -->|Yes| G[Remove enrolled learner]

    G --> H{Waitlist empty?}

    H -->|Yes| I[Keep seat available]
    H -->|No| J[Remove earliest waiting learner]

    J --> K{Eligible for promotion?}

    K -->|No| L[Record skipped learner]
    L --> H

    K -->|Yes| M[Promote learner]
    M --> N[Return DROPPED result]
    I --> N

    D --> O([End])
    F --> O
    N --> O
```

### 13.6 Learner State Diagram

```mermaid
stateDiagram-v2
    [*] --> NotEnrolled

    NotEnrolled --> Enrolled : Eligible and seat available
    NotEnrolled --> Waitlisted : Eligible and course full
    NotEnrolled --> NotEnrolled : Prerequisite failure

    Enrolled --> Enrolled : Duplicate enrollment
    Enrolled --> NotEnrolled : Successful drop

    Waitlisted --> Waitlisted : Duplicate request
    Waitlisted --> Waitlisted : Drop request rejected
    Waitlisted --> Enrolled : Eligible promotion
    Waitlisted --> NotEnrolled : Skipped during promotion
```

### 13.7 Component Diagram

```mermaid
flowchart TD
    subgraph ClientLayer[Client Layer]
        A[Postman / HTTP Client]
    end

    subgraph HttpLayer[HTTP Layer]
        B[WaitlistApi]
        C[CourseController]
        D[JsonResponse]
    end

    subgraph ServiceLayer[Service Layer]
        E[CourseWaitlist]
        F[LearnerRoster]
    end

    subgraph ModelLayer[Model Layer]
        G[Outcome]
        H[Result]
        I[Snapshot]
    end

    subgraph StorageLayer[In-Memory State]
        J[HashSet]
        K[LinkedHashSet]
        L[HashMap]
    end

    A --> B
    B --> C
    C --> E
    C --> D
    E --> F
    E --> H
    E --> I
    H --> G
    E --> J
    E --> K
    F --> L
    D --> A
```

---

## 14. Business Rules and Assumptions

### 14.1 Course Capacity

- Course capacity must be greater than zero.
- Capacity remains fixed throughout the course instance lifecycle.
- Enrollment count cannot exceed course capacity.
- Available seats are calculated dynamically.

```java
availableSeats = capacity - enrolled.size();
```

### 14.2 Enrollment Rules

- A learner must exist in the trusted roster.
- A new applicant must satisfy the prerequisite.
- A learner can hold only one active enrollment.
- A learner cannot exist in both enrollment and waitlist collections.
- Duplicate requests do not create additional records.

### 14.3 Waitlist Rules

- Eligible learners join the waitlist when capacity is full.
- Waitlist ordering follows FIFO.
- Duplicate requests preserve the existing queue position.
- Waitlisted learners cannot drop an enrollment they do not hold.
- Automatic promotion occurs when an enrolled learner drops.

### 14.4 Prerequisite Policy

The application follows a skip-and-remove policy.

When a seat becomes available:

1. Retrieve the earliest waitlisted learner.
2. Remove the learner from the waitlist.
3. Revalidate prerequisite eligibility.
4. Promote the learner if eligible.
5. Record the learner as skipped if ineligible.
6. Continue until an eligible learner is found or the waitlist becomes empty.

An ineligible learner removed during promotion must submit a new enrollment request after becoming eligible.

### Why Skip Ineligible Learners?

- Prevents ineligible learners from blocking eligible learners.
- Maintains FIFO ordering among eligible candidates.
- Ensures available seats are utilized when eligible learners are waiting.
- Avoids retaining entries indefinitely after failed promotion.

### Trade-off

A learner who becomes eligible after being skipped loses their original queue position.

This behavior is an intentional business policy and is documented explicitly.

### 14.5 Eligibility Changes

| Scenario | Expected Behavior |
|----------|-------------------|
| Ineligible learner applies | Reject enrollment |
| Waitlisted learner becomes ineligible | Revalidate when considered for promotion |
| Eligibility restored before promotion | Preserve existing position |
| Learner skipped during promotion | Remove from waitlist |
| Skipped learner becomes eligible again | Allow a new application |
| Enrolled learner becomes ineligible | Preserve existing enrollment |
| All waiting learners become ineligible | Leave the released seat available |

### 14.6 Business Invariants

The following conditions must remain true after every completed service operation.

1. Enrollment count must never exceed capacity.
2. Available seats must never be negative.
3. Enrollment records must be unique.
4. Waitlist entries must be unique.
5. A learner cannot belong to both collections.
6. Ineligible learners cannot receive a new enrollment or promotion.
7. Invalid requests must not modify course membership.
8. Duplicate requests must preserve existing queue positions.
9. A successful drop can promote at most one learner.
10. A completed operation cannot leave an available seat while the waitlist remains nonempty.

---

## 15. Concurrency and Thread Safety

### 15.1 Problem Statement

Multiple clients may attempt to enroll simultaneously.

Consider a course with one available seat and two concurrent enrollment requests.

Without synchronization, both requests could observe the available seat before either request updates the enrollment collection.

This could result in overbooking.

### 15.2 Selected Approach

The application uses synchronized service methods.

```java
public synchronized Result enroll(String id) {
    // Validate and process enrollment
}
```

```java
public synchronized Result drop(String id) {
    // Drop and promote within the same operation
}
```

The same instance monitor protects enrollment, dropping, prerequisite updates and snapshot creation.

### 15.3 Concurrent Enrollment Flow

```mermaid
sequenceDiagram
    participant A as Request A
    participant Service as CourseWaitlist
    participant B as Request B

    A->>Service: Enroll learner A
    activate Service

    B->>Service: Enroll learner B
    Note right of B: Waits for service lock

    Service->>Service: Check available capacity
    Service->>Service: Enroll learner A
    Service-->>A: ENROLLED
    deactivate Service

    activate Service
    Service->>Service: Recheck available capacity
    Service->>Service: Add learner B to waitlist
    Service-->>B: WAITLISTED
    deactivate Service
```

### 15.4 Why Drop and Promotion Must Be Atomic

Consider the following initial state.

| Property | Value |
|----------|-------|
| Capacity | 2 |
| Enrolled | A, B |
| Waitlist | C, D |

Learner A drops the course while learner E submits a new enrollment request.

Assume learner E is eligible and exists in the roster.

If dropping and promotion are processed independently, learner E could occupy the released seat before learner C is promoted.

The application prevents this by performing both operations under the same lock.

The resulting state is:

| Property | Value |
|----------|-------|
| Enrolled | B, C |
| Waitlist | D, E |
| Available Seats | 0 |

### 15.5 Why Not ConcurrentHashMap Alone?

ConcurrentHashMap provides thread-safe individual map operations.

However, the enrollment workflow requires multiple dependent operations:

1. Validate learner membership.
2. Validate eligibility.
3. Check capacity.
4. Update enrollment or waitlist.
5. Maintain consistency across collections.

Thread-safe collections alone do not make this entire workflow atomic.

A shared synchronization mechanism is therefore required.

### 15.6 Why Synchronized Instead of ReentrantLock?

| Feature | Synchronized | ReentrantLock |
|---------|--------------|---------------|
| Lock management | Automatic | Explicit |
| Code complexity | Low | Higher |
| Timed lock acquisition | No | Yes |
| Configurable fairness | No | Yes |
| Suitability for current scope | High | High |

The application does not require timed lock acquisition, interruptible locking or configurable lock fairness.

Synchronized methods provide sufficient coordination with minimal implementation complexity.

### 15.7 Limitations of Synchronization

- Only one synchronized service operation executes at a time per course instance.
- Large waitlists may increase promotion processing time.
- Lock acquisition order is not guaranteed to follow HTTP request arrival order.
- Synchronization does not coordinate multiple JVM instances.

---

## 16. Exception Handling and Validation

The application distinguishes between expected business outcomes and invalid service configuration.

### 16.1 Business Validation

Expected business conditions are represented using structured outcomes.

Examples include:

```java
Outcome.ALREADY_ENROLLED
Outcome.ALREADY_WAITLISTED
Outcome.PREREQUISITE_NOT_MET
Outcome.NOT_ENROLLED
```

These conditions are normal business decisions and are returned through the result model.

### 16.2 Configuration Validation

Invalid application configuration results in an exception.

Examples include:

- Zero capacity.
- Negative capacity.
- Null prerequisite roster.
- Invalid roster learner IDs.
- Null prerequisite status.
- Unknown learner prerequisite updates.

```java
throw new IllegalArgumentException(
    "Provide positive capacity"
);
```

### 16.3 Validation Responsibilities

| Validation | Responsible Component |
|------------|-----------------------|
| HTTP method | CourseController |
| Request path | CourseController |
| Request body | CourseController |
| Query parameters | CourseController |
| Host and Origin | CourseController |
| Learner ID format | LearnerRoster and CourseController |
| Learner existence | LearnerRoster |
| Prerequisite eligibility | LearnerRoster |
| Duplicate enrollment | CourseWaitlist |
| Duplicate waitlist entry | CourseWaitlist |
| Course capacity | CourseWaitlist |
| Drop eligibility | CourseWaitlist |

---

## 17. Security Considerations

Security considerations are applied proportionately to the local assessment environment.

### 17.1 Input Validation

The application validates:

- Missing learner IDs.
- Blank learner IDs.
- Leading and trailing whitespace.
- Invalid path separators.
- Unsupported HTTP methods.
- Unexpected query parameters.
- Unexpected request bodies.
- Unknown learner IDs.

### 17.2 Trusted Prerequisite Management

Clients cannot directly control prerequisite eligibility.

The application maintains eligibility information internally through the trusted roster.

This prevents callers from declaring themselves eligible through request parameters.

### 17.3 Defensive Copying

The application creates defensive copies of input and output collections.

This protects internal application state from accidental external modification.

### 17.4 HTTP Security Controls

| Security Control | Purpose |
|------------------|---------|
| Loopback-only binding | Restricts direct access to the local machine |
| Host validation | Rejects unexpected host values |
| Origin validation | Rejects foreign browser origins |
| Request path limits | Restricts oversized request paths |
| Request timeout | Limits request processing duration |
| Response timeout | Limits response processing duration |
| Bounded worker queue | Limits queued HTTP work |
| Maximum connection limits | Reduces resource exhaustion exposure |
| Cache-Control: no-store | Discourages response caching |
| X-Content-Type-Options: nosniff | Prevents browser content-type sniffing |
| Cross-Origin-Resource-Policy | Restricts cross-origin response usage |

### 17.5 Maven Dependency Security

The project follows these practices:

- Explicit Maven plugin versions.
- Test-only JUnit dependencies.
- No unnecessary third-party runtime dependencies.
- Patched versions of identified build dependencies.
- Strict checksum verification during dependency resolution.
- Dependency advisory checks against the OSV database.

The recorded dependency review checked 56 resolved Maven artifacts and returned no matching advisories at the time of verification.

Refer to `SECURITY.md` and `osv-results.json` for additional details.

### 17.6 Security Limitations

The current implementation does not provide:

- User authentication.
- Role-based authorization.
- HTTPS.
- Persistent audit logging.
- Distributed rate limiting.

Any local caller with access to the application can perform registration operations.

The application is intended for local assessment using synthetic data and should not be exposed publicly.

---

## 18. Time and Space Complexity

Let:

- `n` represent the number of enrolled learners.
- `w` represent the number of waitlisted learners.
- `r` represent the number of learners in the prerequisite roster.
- `k` represent the number of waitlist entries examined during promotion.

### 18.1 Time Complexity

| Operation | Expected Time Complexity |
|-----------|--------------------------|
| Learner existence validation | O(1) average |
| Prerequisite validation | O(1) average |
| Duplicate enrollment validation | O(1) average |
| Duplicate waitlist validation | O(1) average |
| Enrollment | O(1) average |
| Waitlist insertion | O(1) average |
| Drop without promotion | O(1) average |
| Promotion of first eligible learner | O(1) average |
| Promotion after skipping candidates | O(k) average |
| Worst-case queue scan | O(w) |
| Available seat calculation | O(1) |
| Service snapshot creation | O(n + w) |
| HTTP course response with sorted enrollment | O(n log n + w) |

The complexity estimates exclude network latency and lock waiting time.

### 18.2 Space Complexity

| Collection | Space Complexity |
|------------|------------------|
| Enrolled learners | O(n) |
| Waitlisted learners | O(w) |
| Prerequisite roster | O(r) |
| Skipped learner result | O(k) |
| Course snapshot | O(n + w) |

Overall persistent in-memory space complexity:

```text
O(n + w + r)
```

---

## 19. Testing Strategy

Testing focuses on business correctness, validation, concurrency and API behavior.

### 19.1 Unit Testing

Service-level tests validate:

- Enrollment with available capacity.
- Enrollment when the course is full.
- Duplicate enrollment prevention.
- Duplicate waitlist prevention.
- FIFO ordering.
- Prerequisite failure.
- Eligibility changes.
- Invalid requests.
- Repeated drops.
- Immutable snapshots.
- Defensive copying.
- Concurrent enrollment.
- Concurrent drops.

### 19.2 Integration Testing

HTTP integration tests validate:

- API routing.
- HTTP request methods.
- HTTP status codes.
- JSON response structure.
- Enrollment and waitlist transitions.
- Automatic promotion.
- Invalid request handling.
- HTTP security controls.
- Concurrent HTTP requests.

### 19.3 Concurrency Testing

Concurrency tests use multiple worker threads to simulate competing requests.

The tests verify:

- Enrollment never exceeds capacity.
- Duplicate learners are prevented.
- Waitlist uniqueness is maintained.
- Duplicate drops do not trigger multiple promotions.
- Enrollment and waitlist collections remain consistent.

### 19.4 API Testing

The Postman collection contains 14 predefined requests covering the primary application workflow.

The requests include automated assertions for expected HTTP status codes and selected response fields.

### 19.5 Test Execution

Run all automated tests:

```bash
mvn clean test
```

Run service-level tests:

```bash
mvn "-Dtest=CourseWaitlistTest" test
```

Run HTTP integration tests:

```bash
mvn "-Dtest=WaitlistApiTest" test
```

Run the complete build:

```bash
mvn -C clean verify
```

### 19.6 Recorded Test Results

| Test Category | Result |
|---------------|--------|
| Service-level tests | 8/8 passed |
| HTTP integration tests | 7/7 passed |
| Total JUnit tests | 15/15 passed |
| Failed tests | 0 |
| Errors | 0 |
| Skipped tests | 0 |
| HTTP collection request replay | 14/14 passed |
| Concurrent enrollment iterations | 50/50 passed |
| Concurrent duplicate-drop iterations | 50/50 passed |
| Maven build | Successful |

The recorded results reflect AI-assisted execution using OpenJDK 21 and Maven 3.9.9.

Independent candidate verification should be recorded separately.

---

## 20. Alternative Approaches Considered

| Approach | Decision | Reason |
|----------|----------|--------|
| Plain Java | Selected | Sufficient for the required business functionality |
| Spring Boot | Deferred | Additional framework capabilities are unnecessary for the current scope |
| Maven | Selected | Standardized build and dependency management |
| Gradle | Alternative | Additional build customization is unnecessary |
| In-memory storage | Selected | Explicitly permitted by the assessment |
| MySQL or PostgreSQL | Deferred | Persistent storage is outside the current requirement |
| MongoDB | Deferred | External database infrastructure is unnecessary |
| HashSet | Selected | Efficient unique enrollment management |
| LinkedHashSet | Selected | FIFO ordering and duplicate prevention |
| ArrayDeque with HashSet | Alternative | Requires maintaining two coordinated collections |
| PriorityQueue | Deferred | Priority-based ordering is unnecessary |
| Synchronized methods | Selected | Simple atomic business operations |
| ReentrantLock | Alternative | Advanced lock management is unnecessary |
| Distributed locking | Deferred | Single application instance |
| JUnit 5 | Selected | Automated service and integration testing |
| Mockito | Deferred | Real in-memory components provide sufficient test isolation |
| Lombok | Deferred | Java records address the required boilerplate |
| Redis | Deferred | Shared distributed state is outside scope |
| Kafka or RabbitMQ | Deferred | Promotion is synchronous and local |
| Microservices | Deferred | A single bounded service satisfies the requirement |

---

## 21. Limitations and Future Enhancements

### 21.1 Current Limitations

- Supports only one course offering.
- Maintains application state in memory.
- Does not persist data across restarts.
- Uses a predefined learner roster.
- Does not support cancellation of waitlist entries.
- Does not maintain historical enrollment records.
- Does not provide authentication or authorization.
- Supports concurrency within a single JVM instance.
- Uses synchronous waitlist promotion.
- Does not guarantee fairness of thread lock acquisition.

### 21.2 Potential Future Enhancements

If the business requirements expand, the following enhancements could be considered.

| Enhancement | Business Benefit |
|-------------|------------------|
| Persistent database | Retain enrollment information across restarts |
| Database transactions | Maintain consistency across application instances |
| Unique database constraints | Prevent duplicate membership at the persistence layer |
| Spring Boot | Simplify a larger API and application configuration |
| Authentication | Identify requesting users |
| Authorization | Restrict enrollment and administrative operations |
| Audit logging | Track enrollment and prerequisite changes |
| Pagination | Support large enrollment and waitlist responses |
| Monitoring | Improve operational visibility |
| Notifications | Inform learners about successful promotions |
| Multiple course offerings | Support additional registration workflows |
| Waitlist cancellation | Allow learners to withdraw from a queue |

### 21.3 Production Architecture Considerations

A future production implementation could introduce a persistent transactional data store.

```mermaid
flowchart TD
    A[Authenticated Client] --> B[REST Controller]
    B --> C[Registration Service]
    C --> D[Transaction Boundary]
    D --> E[Enrollment Repository]
    D --> F[Waitlist Repository]
    D --> G[Prerequisite Repository]
    E --> H[(Database)]
    F --> H
    G --> H
```

A production implementation would need to ensure that enrollment validation, capacity updates, learner removal and waitlist promotion remain transactionally consistent.

Database-level concurrency controls would be required when multiple application instances process requests.

These enhancements are future considerations and are excluded from the current assessment implementation.

---

## 22. Conclusion

The Course Waitlist application demonstrates the implementation of a bounded business requirement using core Java, Maven, lightweight HTTP APIs and in-memory data structures.

The selected approach provides:

- Clear separation of responsibilities.
- Predictable business behavior.
- Efficient membership validation.
- FIFO waitlist management.
- Duplicate prevention.
- Automatic prerequisite revalidation.
- Atomic drop and promotion operations.
- Thread-safe execution.
- Consistent HTTP responses.
- Automated testing.
- Minimal runtime dependencies.
- Straightforward application setup.

The architecture keeps the business rules independent of HTTP-specific implementation details, allowing the service to evolve if additional requirements are introduced.

The primary engineering objective is to maintain correct enrollment behavior, capacity invariants and queue fairness while keeping the implementation understandable, testable and proportionate to the assessment requirements.

---

## Related Documentation

| Document | Description |
|----------|-------------|
| [README.md](../README.md) | Application setup, execution and testing instructions |
| [DESIGN.md](DESIGN.md) | Technical design specification |
| [AI_USE_RECORD.md](AI_USE_RECORD.md) | AI prompts, contributions and review decisions |
| [VERIFICATION.md](VERIFICATION.md) | Verification methodology and execution evidence |
| [SECURITY.md](SECURITY.md) | Security controls and limitations |
| [test-results.txt](test-results.txt) | Maven test execution results |
| [osv-results.json](osv-results.json) | Dependency advisory scan results |
| [Waitlist.postman_collection.json](Waitlist.postman_collection.json) | Postman API testing collection |