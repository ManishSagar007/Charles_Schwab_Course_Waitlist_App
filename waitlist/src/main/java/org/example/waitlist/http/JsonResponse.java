package org.example.waitlist.http;

import org.example.waitlist.model.Result;
import org.example.waitlist.model.Snapshot;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.TreeSet;
import java.util.stream.Collectors;

final class JsonResponse {
    private JsonResponse() {}

    static void sendSnapshot(HttpExchange exchange, Snapshot s) throws IOException {
        send(exchange, 200, """
            {"capacity":%d,"seatsAvailable":%d,"enrolled":%s,"waitlist":%s}
            """.formatted(s.capacity(), s.seatsAvailable(),
                array(new TreeSet<>(s.enrolled())), array(s.waitlist())));
    }

    static void sendResult(HttpExchange exchange, Result result) throws IOException {
        int status = switch (result.outcome()) {
            case LEARNER_REGISTERED, ENROLLED, WAITLISTED -> 201;
            case PREREQUISITE_UPDATED, ALREADY_ENROLLED, ALREADY_WAITLISTED, DROPPED -> 200;
            case INVALID_LEARNER -> 400;
            case UNKNOWN_LEARNER -> 404;
            case LEARNER_ALREADY_EXISTS, NOT_ENROLLED -> 409;
            case PREREQUISITE_NOT_MET -> 422;
        };
        send(exchange, status, """
            {"outcome":"%s","promoted":%s,"skipped":%s}
            """.formatted(result.outcome(), quote(result.promoted()), array(result.skipped())));
    }

    private static String array(Collection<String> ids) {
        return ids.stream().map(JsonResponse::quote).collect(Collectors.joining(",", "[", "]"));
    }

    private static String quote(String id) {
        if (id == null) return "null";
        StringBuilder json = new StringBuilder("\"");
        for (char c : id.toCharArray()) {
            if (c < 32) json.append(String.format("\\u%04x", (int) c));
            else {
                if (c == '"' || c == '\\') json.append('\\');
                json.append(c);
            }
        }
        return json.append('"').toString();
    }

    static void error(HttpExchange exchange, int status, String outcome) throws IOException {
        send(exchange, status, "{\"outcome\":\"" + outcome + "\"}");
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] data = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Cross-Origin-Resource-Policy", "same-origin");
        boolean head = exchange.getRequestMethod().equals("HEAD");
        exchange.sendResponseHeaders(status, head ? -1 : data.length);
        if (!head) exchange.getResponseBody().write(data);
    }
}
