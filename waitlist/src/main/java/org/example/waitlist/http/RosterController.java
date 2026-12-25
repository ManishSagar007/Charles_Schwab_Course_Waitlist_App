package org.example.waitlist.http;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.sun.net.httpserver.HttpExchange;
import org.example.waitlist.service.CourseWaitlist;

import java.io.IOException;
import java.util.regex.Pattern;

import static org.example.waitlist.http.JsonResponse.error;
import static org.example.waitlist.http.JsonResponse.sendResult;

/** Local administrative operations. No roster writes without the server's token. */
final class RosterController {
    private static final int MAX_BYTES = 4096;
    private static final Pattern UPDATE = Pattern.compile("/api/learners/([^/]*)/prerequisite");
    private static final JsonFactory JSON = JsonFactory.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    private final CourseWaitlist course;

    RosterController(CourseWaitlist course) {
        this.course = course;
    }

    void handle(HttpExchange exchange, String path) throws IOException {
        var update = UPDATE.matcher(path);
        boolean create = path.equals("/api/learners");
        if (!create && !update.matches()) {
            error(exchange, 404, "ROUTE_NOT_FOUND");
            return;
        }
        String method = create ? "POST" : "PATCH";
        if (!method.equals(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Allow", method);
            error(exchange, 405, "METHOD_NOT_ALLOWED");
            return;
        }

        var headers = exchange.getRequestHeaders();
        if (exchange.getRequestURI().getRawQuery() != null) {
            error(exchange, 400, "QUERY_NOT_ALLOWED");
            return;
        }
        String type = headers.getFirst("Content-Type");
        if (type == null || !type.split(";", 2)[0].strip().equalsIgnoreCase("application/json")) {
            error(exchange, 415, "JSON_REQUIRED");
            return;
        }
        byte[] body = exchange.getRequestBody().readNBytes(MAX_BYTES + 1);
        if (body.length > MAX_BYTES) {
            exchange.getResponseHeaders().set("Connection", "close");
            error(exchange, 413, "BODY_TOO_LARGE");
            return;
        }

        Change change;
        try {
            change = parse(body, create);
        } catch (IOException | IllegalArgumentException malformed) {
            error(exchange, 400, "INVALID_ROSTER_REQUEST");
            return;
        }
        sendResult(exchange, create
                ? course.registerLearner(change.id(), change.completed())
                : course.updatePrerequisite(update.group(1), change.completed()));
    }

    private record Change(String id, boolean completed) {
    }

    private static Change parse(byte[] body, boolean create) throws IOException {
        String id = null;
        Boolean completed = null;
        try (JsonParser parser = JSON.createParser(body)) {
            require(parser.nextToken() == JsonToken.START_OBJECT);
            while (parser.nextToken() != JsonToken.END_OBJECT) {
                require(parser.currentToken() == JsonToken.FIELD_NAME);
                String field = parser.currentName();
                JsonToken value = parser.nextToken();
                if (create && field.equals("learnerId")) {
                    require(value == JsonToken.VALUE_STRING);
                    id = parser.getText();
                } else {
                    require(field.equals("prerequisiteCompleted"));
                    require(value == JsonToken.VALUE_TRUE || value == JsonToken.VALUE_FALSE);
                    completed = parser.getBooleanValue();
                }
            }
            require(parser.nextToken() == null && completed != null && (!create || id != null));
        }
        return new Change(id, completed);
    }

    private static void require(boolean valid) {
        if (!valid) throw new IllegalArgumentException();
    }
}