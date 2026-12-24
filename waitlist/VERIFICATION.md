# Verification

Maven 3.9.9 and OpenJDK 21.0.13.1 ran the security revision with a fresh local repository
using mvn -C -B clean verify. Run mvn -C clean verify to check strict checksums.
Java source and bytecode target 17. The installed runtime lacked the Java 17
API image, so compatibility was not exercised on a Java 17 runtime.

All 15 JUnit tests passed. See test-results.txt for the Maven log with local
paths shortened. CourseWaitlistTest has eight tests and WaitlistApiTest has
seven tests against ephemeral HTTP servers.

| Criteria | Evidence |
| --- | --- |
| 1 and 2 | enrollment and fillsAndPreservesFifoOnRetries cover capacity, duplicate membership and order |
| 3 and 4 | fifo, eligibility, exhaustedQueue and rechecksPrerequisites verify promotion, revocation and restoration |
| 5 | invalidRequests, isolation and HTTP rejection tests check state before and after bad calls |
| 6 | Two service tests each race eight workers 50 times. The HTTP suite also sends eight competing requests for one seat |
| 7 | AI_USE_RECORD.md records assistance and pending human review |

The original pre-refactor JAR was launched on port 18080. A and B enrolled, C waited,
a retry kept C in place, X received 422, dropping A promoted C and repeating
the drop returned 409. GET reported B and C enrolled with zero free seats.
A separate HTTP client replayed all 14 collection requests on a fresh JAR
and checked the expected statuses and fields. Postman's own UI was not used.

For independent review, trace a revoked queue head in rechecksPrerequisites,
run mvn clean verify and compare the live responses with the README. Record
your own observations and decisions before submitting the assessment.

After the split into nine files, Maven clean verify passed all 13 tests.
The rebuilt dist JAR started on port 18081. A separate HTTP client replayed
the same 14 collection requests and verified every expected status and field,
including promotion of C and preservation of D in the queue.
