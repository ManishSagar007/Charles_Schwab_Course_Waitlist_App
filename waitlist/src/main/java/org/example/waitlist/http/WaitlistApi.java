package org.example.waitlist.http;

import org.example.waitlist.service.CourseWaitlist;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** HTTP adapter for a single local offering. The service owns all state changes. */
public final class WaitlistApi implements AutoCloseable {
    private final HttpServer server;
    private final ExecutorService workers = new ThreadPoolExecutor(
            8, 8, 0L, TimeUnit.MILLISECONDS, new ArrayBlockingQueue<>(64));

    public WaitlistApi(CourseWaitlist course, int port) throws IOException {
        this(course, port, null);
    }

    public WaitlistApi(CourseWaitlist course, int port, String token) throws IOException {
        Objects.requireNonNull(course);
        var controller = new CourseController(course, token);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", controller);
        server.setExecutor(workers);
        server.start();
    }

    public int port() { return server.getAddress().getPort(); }

    @Override public void close() {
        server.stop(0);
        workers.shutdownNow();
    }

}
