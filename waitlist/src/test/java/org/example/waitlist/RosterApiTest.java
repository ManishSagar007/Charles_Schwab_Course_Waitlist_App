package org.example.waitlist;

import org.example.waitlist.http.WaitlistApi;
import org.junit.jupiter.api.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class RosterApiTest {
    private final String token = UUID.randomUUID().toString();
    private static final String PATH = "/api/learners";
    private static final String BODY = """
            {"learnerId":"demo","prerequisiteCompleted":true}
            """;
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private WaitlistApi api;

    @BeforeEach
    void start() throws Exception {
        api = new WaitlistApi(WaitlistApplication.newCourse(1), 0, token);
    }

    @AfterEach
    void close() {
        api.close();
    }

    private String call(String method, String path, String body, String key, int status) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + api.port() + path))
                .timeout(Duration.ofSeconds(5))
                .method(method, HttpRequest.BodyPublishers.ofString(body));
        if (key != null) request.header("Authorization", "Bearer " + key);
        if (!body.isEmpty()) request.header("Content-Type", "application/json");
        var response = CLIENT.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), response.body());
        return response.body();
    }

    @Test
    void requiresTokenForBothWrites() throws Exception {
        call("POST", PATH, BODY, null, 401);
        call("POST", PATH, BODY, "wrong", 401);
        call("PUT", "/api/enrollments/demo", "", token, 404);
        call("POST", PATH, BODY, token, 201);
        call("PATCH", PATH + "/demo/prerequisite", "{\"prerequisiteCompleted\":false}", null, 401);
        assertTrue(call("PUT", "/api/enrollments/demo", "", token, 201).contains("ENROLLED"));
    }

    @Test
    void rejectsInvalidPayloads() throws Exception {
        for (String invalid : new String[]{"{", "{}", BODY + "{}", BODY.replace("true", "1"),
                BODY.replace("true", "null"), BODY.replace("true", "\"true\""),
                BODY.replace("true", "true,\"extra\":1"), BODY.replace("true", "true,\"learnerId\":\"a\"")}) {
            call("POST", PATH, invalid, token, 400);
        }
        call("POST", PATH, "", token, 415);
        call("POST", PATH, "x".repeat(4097), token, 413);
        call("POST", PATH + "?eligible=true", BODY, token, 400);
        call("PATCH", PATH + "/demo/prerequisite", BODY, token, 400);
        call("PATCH", PATH + "/demo/prerequisite", "{\"prerequisiteCompleted\":true}", token, 404);
        call("POST", PATH, BODY, token, 201);
        call("POST", PATH, BODY, token, 409);
    }

    @Test
    void revocationSkipsFirstCandidate() throws Exception {
        for (String id : new String[]{"first", "second", "third"}) {
            call("POST", PATH, BODY.replace("demo", id), token, 201);
            call("PUT", "/api/enrollments/" + id, "", token, 201);
        }
        call("PATCH", PATH + "/second/prerequisite", "{\"prerequisiteCompleted\":false}", token, 200);
        assertEquals("{\"outcome\":\"DROPPED\",\"promoted\":\"third\",\"skipped\":[\"second\"]}",
                call("DELETE", "/api/enrollments/first", "", token, 200).strip());
    }

    @Test
    void unauthorizedEnrollmentDoesNotTakeASeatOrJoinQueue() throws Exception {
        call("POST", PATH, BODY, token, 201);
        call("POST", PATH, BODY.replace("demo", "next"), token, 201);
        String before = call("GET", "/api/course", "", null, 200);
        String failure = call("PUT", "/api/enrollments/demo", "", null, 401);
        assertTrue(failure.contains("ADMIN_TOKEN_REQUIRED"));
        assertEquals(before, call("GET", "/api/course", "", null, 200));
        call("PUT", "/api/enrollments/demo", "", token, 201);
        String full = call("GET", "/api/course", "", null, 200);
        call("PUT", "/api/enrollments/next", "", "wrong", 401);
        assertEquals(full, call("GET", "/api/course", "", null, 200));
    }

    @Test
    void unauthorizedDropCannotPromoteAnyone() throws Exception {
        for (String id : new String[]{"demo", "next", "last"}) {
            call("POST", PATH, BODY.replace("demo", id), token, 201);
            call("PUT", "/api/enrollments/" + id, "", token, 201);
        }
        String before = call("GET", "/api/course", "", null, 200);
        for (String key : new String[]{null, "wrong", "Bearer " + token}) {
            call("DELETE", "/api/enrollments/demo", "", key, 401);
            assertEquals(before, call("GET", "/api/course", "", null, 200));
        }
        assertTrue(call("DELETE", "/api/enrollments/demo", "", token, 200)
                .contains("\"promoted\":\"next\""));
    }
}