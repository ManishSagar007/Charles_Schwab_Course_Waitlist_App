package org.example.waitlist;

import org.example.waitlist.http.WaitlistApi;
import org.example.waitlist.service.CourseWaitlist;
import java.io.IOException;
import java.util.Map;

public final class WaitlistApplication {
    public static void main(String[] args) throws IOException {
        // Set JDK server limits before it initializes in this standalone JVM.
        System.setProperty("jdk.httpserver.maxConnections", "64");
        System.setProperty("sun.net.httpserver.maxReqTime", "15");
        System.setProperty("sun.net.httpserver.maxRspTime", "15");
        System.setProperty("sun.net.httpserver.maxReqHeaders", "64");
        System.setProperty("sun.net.httpserver.maxReqHeaderSize", "16384");
        var course = new CourseWaitlist(2, Map.of(
                "A", true, "B", true, "C", true, "D", true, "X", false));
        var api = new WaitlistApi(course, args.length == 0 ? 8080 : Integer.parseInt(args[0]));
        Runtime.getRuntime().addShutdownHook(new Thread(api::close));
        System.out.println("Listening at http://127.0.0.1:" + api.port() + "/api/course");
    }

}
