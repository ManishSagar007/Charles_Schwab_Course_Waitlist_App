package org.example.waitlist.http;

import org.example.waitlist.service.CourseWaitlist;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import static org.example.waitlist.http.JsonResponse.*;

final class CourseController implements HttpHandler {
    private static final String COURSE = "/api/course";
    private static final String ENROLLMENTS = "/api/enrollments";
    private final CourseWaitlist course;

    CourseController(CourseWaitlist course) {
        this.course = course;
    }

    // Accept only local authorities. Browser requests must be same-origin.
    private static boolean isLocalRequest(HttpExchange exchange) {
        var headers = exchange.getRequestHeaders();
        var hosts = headers.get("Host");
        if (hosts == null || hosts.size() != 1) return false;
        String host = hosts.get(0);
        int port = exchange.getLocalAddress().getPort();
        String suffix = port == 80 ? "" : ":" + port;
        if (!host.equalsIgnoreCase("localhost" + suffix)
                && !host.equals("127.0.0.1" + suffix)) return false;
        var origins = headers.get("Origin");
        return origins == null || (origins.size() == 1
                && origins.get(0).equalsIgnoreCase("http://" + host));
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            var uri = exchange.getRequestURI();
            if (!isLocalRequest(exchange)) {
                error(exchange, 403, "LOCAL_REQUEST_REQUIRED");
                return;
            }
            if (uri.isAbsolute() || uri.getRawAuthority() != null || uri.getRawFragment() != null) {
                error(exchange, 400, "INVALID_TARGET");
                return;
            }
            if (uri.getRawPath().length() > 1024) {
                error(exchange, 414, "PATH_TOO_LONG");
                return;
            }
            String path = uri.getPath();
            String method = exchange.getRequestMethod();
            boolean read = COURSE.equals(path);
            if (!read && !ENROLLMENTS.equals(path) && !path.startsWith(ENROLLMENTS + "/")) {
                error(exchange, 404, "ROUTE_NOT_FOUND");
                return;
            }
            if (read ? !method.equals("GET") : !(method.equals("PUT") || method.equals("DELETE"))) {
                exchange.getResponseHeaders().set("Allow", read ? "GET" : "PUT, DELETE");
                error(exchange, 405, "METHOD_NOT_ALLOWED");
                return;
            }
            var headers = exchange.getRequestHeaders();
            var lengths = headers.get("Content-Length");
            if (uri.getRawQuery() != null || headers.containsKey("Transfer-Encoding")
                    || (lengths != null && (lengths.size() != 1 || !"0".equals(lengths.get(0))))) {
                exchange.getResponseHeaders().set("Connection", "close");
                error(exchange, 400, "NO_QUERY_OR_BODY_ALLOWED");
                return;
            }
            if (read) {
                sendSnapshot(exchange, course.snapshot());
                return;
            }

            String id = path.length() <= ENROLLMENTS.length() ? "" :
                    path.substring(ENROLLMENTS.length() + 1);
            if (id.contains("/") || id.contains("\\") || id.contains("\uFFFD")
                    || id.codePoints().anyMatch(Character::isISOControl)) {
                error(exchange, 400, "INVALID_LEARNER");
                return;
            }
            var result = method.equals("PUT") ? course.enroll(id) : course.drop(id);
            sendResult(exchange, result);
        } finally {
            exchange.close();
        }
    }
}
