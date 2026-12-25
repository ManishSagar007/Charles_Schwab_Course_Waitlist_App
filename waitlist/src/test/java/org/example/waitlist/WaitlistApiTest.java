package org.example.waitlist;

import org.example.waitlist.service.CourseWaitlist;
import org.example.waitlist.http.WaitlistApi;
import org.example.waitlist.model.Snapshot;
import org.junit.jupiter.api.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import static org.junit.jupiter.api.Assertions.*;

class WaitlistApiTest {
    private static final String PATH = "/api/enrollments/";
    private final CourseWaitlist course = new CourseWaitlist(1,
            Map.of("A", true, "B", true, "C", true, "D", true, "X", false));
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1).build();
    private final String token = UUID.randomUUID().toString();
    private WaitlistApi api;

    @BeforeEach
    void start() throws Exception {
        api = new WaitlistApi(course, 0, token);
    }

    @AfterEach
    void stop() {
        api.close();
    }

    private HttpRequest request(String method, String path, String body) {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + api.port() + path))
                .timeout(Duration.ofSeconds(10))
                .method(method, HttpRequest.BodyPublishers.ofString(body));
        if (!method.equals("GET")) builder.header("Authorization", "Bearer " + token);
        return builder.build();
    }

    private String check(String method, String path, String body, int status, String expected)
            throws Exception {
        var response = CLIENT.send(request(method, path, body), HttpResponse.BodyHandlers.ofString());
        assertEquals(status, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("Content-Type").orElseThrow().startsWith("application/json"));
        assertTrue(response.body().contains(expected), response.body());
        return response.body().strip();
    }

    private String action(String method, String id, int status, String outcome) throws Exception {
        return check(method, PATH + id, "", status, "\"outcome\":\"" + outcome + "\"");
    }

    @Test
    void fillsAndPreservesFifoOnRetries() throws Exception {
        action("PUT", "A", 201, "ENROLLED");
        action("PUT", "A", 200, "ALREADY_ENROLLED");
        action("PUT", "B", 201, "WAITLISTED");
        action("PUT", "C", 201, "WAITLISTED");
        action("PUT", "B", 200, "ALREADY_WAITLISTED");
        assertEquals("""
                {"capacity":1,"seatsAvailable":0,"enrolled":["A"],"waitlist":["B","C"]}
                """.strip(), check("GET", "/api/course", "", 200, "seatsAvailable"));
        assertEquals("""
                {"outcome":"DROPPED","promoted":"B","skipped":[]}
                """.strip(), action("DELETE", "A", 200, "DROPPED"));
        action("DELETE", "A", 409, "NOT_ENROLLED");
        assertEquals(new Snapshot(1, Set.of("B"), List.of("C")), course.snapshot());
    }

    @Test
    void rechecksPrerequisites() throws Exception {
        action("PUT", "X", 422, "PREREQUISITE_NOT_MET");
        action("PUT", "A", 201, "ENROLLED");
        action("PUT", "X", 422, "PREREQUISITE_NOT_MET");
        action("PUT", "B", 201, "WAITLISTED");
        action("PUT", "C", 201, "WAITLISTED");
        course.updatePrerequisite("B", false);
        assertEquals("""
                {"outcome":"DROPPED","promoted":"C","skipped":["B"]}
                """.strip(), action("DELETE", "A", 200, "DROPPED"));
        assertEquals(new Snapshot(1, Set.of("C"), List.of()), course.snapshot());
    }

    @Test
    void rejectsMalformedAndUnknownIdsWithoutMutation() throws Exception {
        action("PUT", "A", 201, "ENROLLED");
        action("PUT", "B", 201, "WAITLISTED");
        var before = course.snapshot();
        for (String method : List.of("PUT", "DELETE")) {
            for (String id : List.of("", "%20", "%20A", "A%20", "A%00", "A/B", "A%2FB"))
                action(method, id, 400, "INVALID_LEARNER");
            action(method, "Z", 404, "UNKNOWN_LEARNER");
        }
        action("DELETE", "B", 409, "NOT_ENROLLED");
        action("DELETE", "C", 409, "NOT_ENROLLED");
        assertEquals(before, course.snapshot());
    }

    @Test
    void blocksOverridesAndUnsupportedRoutes() throws Exception {
        var before = course.snapshot();
        check("PUT", PATH + "X?eligible=true", "", 400, "NO_QUERY_OR_BODY_ALLOWED");
        check("PUT", PATH + "A", "{\"eligible\":true}", 400, "NO_QUERY_OR_BODY_ALLOWED");
        check("POST", PATH + "A", "", 405, "METHOD_NOT_ALLOWED");
        check("DELETE", "/api/course", "", 405, "METHOD_NOT_ALLOWED");
        check("GET", "/api/unknown", "", 404, "ROUTE_NOT_FOUND");
        assertEquals(before, course.snapshot());
    }

    @Test
    void oneSeatUnderConcurrentHttpRequests() {
        var calls = List.of("A", "B", "C", "D", "A", "B", "C", "D").stream()
                .map(id -> CLIENT.sendAsync(request("PUT", PATH + id, ""), HttpResponse.BodyHandlers.ofString()))
                .toList();
        var replies = calls.stream().map(CompletableFuture::join).toList();
        assertEquals(4, replies.stream().filter(r -> r.statusCode() == 201).count());
        assertEquals(4, replies.stream().filter(r -> r.statusCode() == 200).count());
        var state = course.snapshot();
        assertEquals(1, state.enrolled().size());
        assertEquals(3, state.waitlist().size());
        var all = new HashSet<>(state.enrolled());
        all.addAll(state.waitlist());
        assertEquals(Set.of("A", "B", "C", "D"), all);
    }

    @Test
    void rejectsForeignOriginWithoutEnrolling() throws Exception {
        var req = HttpRequest.newBuilder(request("PUT", PATH + "A", ""), (k, v) -> true)
                .header("Origin", "https://example.org").build();
        var response = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
        assertEquals(403, response.statusCode());
        assertTrue(course.snapshot().enrolled().isEmpty());
    }

    @Test
    void limitsPathsAndProtectsResponses() throws Exception {
        check("PUT", PATH + "A".repeat(1050), "", 414, "PATH_TOO_LONG");
        assertTrue(course.snapshot().enrolled().isEmpty());
        var response = CLIENT.send(request("GET", "/api/course", ""), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
        assertEquals("nosniff", response.headers().firstValue("X-Content-Type-Options").orElseThrow());
        assertEquals("same-origin", response.headers().firstValue("Cross-Origin-Resource-Policy").orElseThrow());
    }
}