package org.example.waitlist;

import org.example.waitlist.http.WaitlistApi;
import org.example.waitlist.service.CourseWaitlist;

import java.io.IOException;
import java.util.Map;

public final class WaitlistApplication {
    private WaitlistApplication() {}

    static CourseWaitlist newCourse(int capacity) {
        return new CourseWaitlist(capacity, Map.of());
    }

    public static void main(String[] args) throws IOException {
        System.setProperty("jdk.httpserver.maxConnections", "64");
        System.setProperty("sun.net.httpserver.maxReqTime", "15");
        System.setProperty("sun.net.httpserver.maxRspTime", "15");
        System.setProperty("sun.net.httpserver.maxReqHeaders", "64");
        System.setProperty("sun.net.httpserver.maxReqHeaderSize", "16384");

        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        int capacity = Integer.parseInt(System.getProperty("waitlist.capacity", "2"));
        String token = System.getenv("WAITLIST_ADMIN_TOKEN");
        if (token == null) {
            throw new IllegalStateException("Set WAITLIST_ADMIN_TOKEN before starting. See README.md.");
        }
        var api = new WaitlistApi(newCourse(capacity), port, token);
        Runtime.getRuntime().addShutdownHook(new Thread(api::close));
        System.out.println("Listening at http://127.0.0.1:" + api.port() + "/api/course");
    }
}
