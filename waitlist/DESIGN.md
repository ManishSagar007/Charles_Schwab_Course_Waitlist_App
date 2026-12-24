# Course waitlist design

One `CourseWaitlist` instance manages one offering with a fixed, positive capacity.
The key decision is to release a seat and promote the next eligible learner in
**one synchronized operation**. A new request cannot take that seat while the
service is checking the queue.

## Architecture and design patterns

The application has a small HTTP layer, a service layer and immutable response
models. The service owns the in-memory collections. The same service can run
under the JDK HTTP server or directly in a JUnit test.

| Pattern | Implementation | Why it fits |
| --- | --- | --- |
| Front Controller | `WaitlistApi` registers one `CourseController` for the root path. | All three endpoints use the same request checks and routing rules. |
| Service Layer | `CourseWaitlist` exposes `enroll`, `drop`, `snapshot` and the trusted `updatePrerequisite` operation. | Capacity and queue rules apply to every caller, including direct Java callers. |
| Constructor injection | `WaitlistApplication` creates the course and passes it to `WaitlistApi`, which passes it to `CourseController`. | Workers share one course. Tests can supply a fresh course with a different capacity. |
| Data Transfer Object (DTO) | `Result` carries the write outcome, promoted ID and skipped IDs. `Snapshot` carries the course state. | The HTTP layer can serialize a stable result after the service releases the lock. |
| Monitor Object | The synchronized methods of `CourseWaitlist` use the same instance monitor. | Enrollment, promotion, eligibility changes and reads cannot interleave inside a state transition. |

## Design principles

- **Single responsibility and separation of concerns.** `WaitlistApi` owns server lifecycle, `CourseController` handles HTTP requests, `LearnerRoster` validates roster membership and eligibility, and `JsonResponse` maps outcomes to HTTP status codes and JSON. Adjusting a status code leaves the promotion rule untouched.
- **Encapsulation and defensive copying.** The roster copies its input map. The service keeps the collections private. The records copy their collections so callers cannot change the queue or observe later changes through an earlier snapshot.
- **Idempotency.** Repeating a PUT preserves membership and position. Repeating a successful DELETE without intervening re-enrollment returns a conflict and cannot promote a second learner. The state remains the same even when the response code differs.
- **Keep it simple.** One fixed policy and an in-memory store cover the assessment. A configurable policy engine, database and background promotion job would add coordination work to a single-course operation.

## API design

The path identifies the learner. Only the trusted roster supplies eligibility.
Clients send no body or query string. The server decides whether a successful
application takes a seat or joins the queue.

| Request | Service call | Success and retry behavior |
| --- | --- | --- |
| `PUT /api/enrollments/{learnerId}` | `enroll(id)` | 201 for new enrollment or waitlisting. 200 for existing membership. |
| `DELETE /api/enrollments/{learnerId}` | `drop(id)` | 200 with promotion details. 409 if the learner holds no seat, including a waiting learner. |
| `GET /api/course` | `snapshot()` | 200 with capacity, available seats, sorted enrolled IDs and waiting IDs in FIFO order. |

### Request and response flow

```mermaid
sequenceDiagram
    participant Client
    participant Controller as CourseController
    participant Service as CourseWaitlist
    participant Roster as LearnerRoster
    participant JSON as JsonResponse
    Client->>Controller: HTTP request
    alt Invalid HTTP request
        Controller->>JSON: Send request error
    else GET course
        Controller->>Service: snapshot()
        Service-->>Controller: Immutable Snapshot
        Controller->>JSON: sendSnapshot
    else PUT or DELETE
        Controller->>Service: enroll(id) or drop(id)
        Service->>Roster: Validate learner ID
        opt Eligibility check required
            Service->>Roster: Check applicant or queue candidate
        end
        Service-->>Controller: Result
        Controller->>JSON: sendResult
    end
    JSON-->>Client: HTTP status and JSON
```

The JDK server dispatches each request to a worker. The controller checks
the host and origin, request target, path length, route, method, query and
body headers before invoking the service. The controller rejects malformed
path segments. The service distinguishes invalid IDs from unknown learners.

Transport errors include an `outcome` field. Service write results also include
`promoted` and `skipped`. For example, an unknown learner returns HTTP 404 with
`{"outcome":"UNKNOWN_LEARNER","promoted":null,"skipped":[]}`. The JDK may reject
malformed HTTP before the controller can produce JSON. See the
[response table](../README.md#contract) for the full application contract.

### Enrollment decisions

1. Reject a malformed ID or an ID outside the roster. IDs are case-sensitive, nonempty and unchanged by Java `strip()`. Internal spaces are allowed.
2. Return the existing membership before checking eligibility. A retry after a prerequisite change preserves queue position.
3. Reject a new application with HTTP 422 if the prerequisite flag is false.
4. If a seat is free, add the learner to the enrolled set. Otherwise append the learner to the queue.

### Drop and FIFO promotion

```mermaid
flowchart TD
    A["Drop a known learner"] --> B{"Holds a seat?"}
    B -->|No| C["409 · State unchanged"]
    B -->|Yes| D["Remove enrollment"]
    D --> E{"Queue empty?"}
    E -->|Yes| F["Leave seat open"]
    E -->|No| G["Remove first waiting ID"]
    G --> H{"Eligible now?"}
    H -->|No| I["Record skipped ID"]
    I --> E
    H -->|Yes| J["Enroll candidate and stop"]
    J --> K["200 · Return promotion and skips"]
    F --> K
```

A trusted prerequisite change leaves existing seats intact. A waiting learner
who qualifies again before reaching the front keeps their position. Once
skipped, the learner must qualify and reapply. If the course is full, that
application goes to the tail. There is no separate waitlist cancellation API.

### Worked example with two seats

| Action | Enrolled | Waiting, first to last | Decision |
| --- | --- | --- | --- |
| PUT A, then PUT B | A, B | Empty | Both seats filled |
| PUT C, then PUT D | A, B | C, D | Both join the queue |
| Repeat PUT C | A, B | C, D | C keeps first place |
| Service calls `updatePrerequisite("C", false)` | A, B | C, D | Eligibility will be checked at promotion |
| DELETE A | B, D | Empty | C is skipped and D takes the seat |
| Repeat DELETE A | B, D | Empty | 409, no change |

The first DELETE returns HTTP 200 with this body.

```json
{"outcome":"DROPPED","promoted":"D","skipped":["C"]}
```

The roster update is a trusted Java call. The Postman collection uses the
unchanged demo roster, so it promotes C and leaves D waiting. The JUnit test
`rechecksPrerequisites` exercises the skipped-candidate branch with a one-seat fixture.

## Data structures and invariants

| State | Representation | Guarantee |
| --- | --- | --- |
| Capacity | Positive final integer | Available seats equal capacity minus enrolled count and never fall below zero. |
| Prerequisites | Private `HashMap<String, Boolean>` | Only known learners have a completion flag. Invalid configuration or an unknown update throws `IllegalArgumentException`. |
| Enrolled | `HashSet<String>` | Each learner holds at most one seat. |
| Waiting | `LinkedHashSet<String>` | IDs are unique and iteration preserves insertion order. |

The service checks both groups before insertion and removes the queue entry
before promotion. No learner belongs to both groups. A completed operation
cannot leave a free seat alongside a nonempty queue. GET copies both groups
while holding the lock. Only the enrolled copy is sorted for display.

## Tradeoffs and verification

Enrollment takes constant time on average. A drop examines the queue through
the first eligible learner, potentially the whole queue. Long scans block other
operations on this course. FIFO follows successful insertion order. Concurrent
network arrival times do not determine lock acquisition order.

The local demo has no authentication or persistence. Restarting clears state,
and separate JVMs cannot coordinate seats. See [security limits](SECURITY.md).

| Behavior to check | JUnit examples |
| --- | --- |
| Duplicate requests and FIFO | `enrollment`, `fifo`, `fillsAndPreservesFifoOnRetries` |
| Revocation and an exhausted queue | `eligibility`, `exhaustedQueue`, `rechecksPrerequisites` |
| Rejected requests and immutable state | `invalidRequests`, `isolation`, `rejectsMalformedAndUnknownIdsWithoutMutation` |
| Competing operations | `concurrentEnrollment`, `concurrentDrops`, `oneSeatUnderConcurrentHttpRequests` |

Run `mvn clean verify` from the project root. [Verification notes](VERIFICATION.md)
describe the build environment and HTTP checks.
