package org.example.waitlist;

import org.example.waitlist.service.CourseWaitlist;
import org.example.waitlist.model.Result;
import org.example.waitlist.model.Outcome;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.*;

public class CourseWaitlistTest {
    private static CourseWaitlist course(int capacity, String... requests) {
        var c = new CourseWaitlist(capacity, Map.of(
                "A", true, "B", true, "C", true, "D", true, "X", false));
        for (String id : requests) c.enroll(id);
        return c;
    }

    private static void eq(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + ", got " + actual);
        }
    }

    private static void rejects(Class<? extends RuntimeException> type, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            if (type.isInstance(ex)) return;
            throw ex;
        }
        throw new AssertionError("Expected " + type);
    }

    private static void state(CourseWaitlist c, Set<String> enrolled, String... queue) {
        var s = c.snapshot();
        eq(enrolled, s.enrolled());
        eq(List.of(queue), s.waitlist());
        eq(s.capacity() - enrolled.size(), s.seatsAvailable());
        if (s.seatsAvailable() < 0 || (queue.length > 0 && s.seatsAvailable() > 0))
            throw new AssertionError(s);
    }

    @Test
    void enrollment() {
        var c = course(2);
        eq(Outcome.ENROLLED, c.enroll("A").outcome());
        eq(Outcome.ALREADY_ENROLLED, c.enroll("A").outcome());
        eq(1, c.snapshot().seatsAvailable());
        eq(Outcome.ENROLLED, c.enroll("B").outcome());
        eq(Outcome.WAITLISTED, c.enroll("C").outcome());
        c.enroll("D");
        eq(Outcome.ALREADY_WAITLISTED, c.enroll("C").outcome());
        state(c, Set.of("A","B"), "C","D");
    }

    @Test
    void fifo() {
        var c = course(1,"A","B","C");
        eq(Outcome.NOT_ENROLLED, c.drop("B").outcome());
        eq(Outcome.NOT_ENROLLED, c.drop("D").outcome());
        state(c, Set.of("A"), "B","C");
        eq(new Result(Outcome.DROPPED,"B",List.of()), c.drop("A"));
        eq(Outcome.NOT_ENROLLED, c.drop("A").outcome());
        state(c, Set.of("B"), "C");
        eq("C", c.drop("B").promoted());
        eq(null, c.drop("C").promoted());
        state(c, Set.of());
        eq(Outcome.ENROLLED, c.enroll("C").outcome());
    }

    @Test
    void eligibility() {
        var c = course(1);
        eq(Outcome.PREREQUISITE_NOT_MET, c.enroll("X").outcome());
        state(c, Set.of());
        c.enroll("A");
        eq(Outcome.PREREQUISITE_NOT_MET, c.enroll("X").outcome());
        c.enroll("B");
        c.enroll("C");
        c.enroll("D");
        c.updatePrerequisite("A", false);
        c.updatePrerequisite("B", false);
        eq(Outcome.ALREADY_WAITLISTED, c.enroll("B").outcome());
        state(c, Set.of("A"), "B","C","D");
        var result = c.drop("A");
        eq(List.of("B"), result.skipped());
        eq("C", result.promoted());
        eq(Outcome.PREREQUISITE_NOT_MET, c.enroll("B").outcome());
        c.updatePrerequisite("B", true);
        c.enroll("B");
        state(c, Set.of("C"), "D","B");
        c.updatePrerequisite("D", false);
        c.updatePrerequisite("D", true);
        eq("D", c.drop("C").promoted());
        state(c, Set.of("D"), "B");
    }

    @Test
    void exhaustedQueue() {
        var c = course(1,"A","B","C");
        c.updatePrerequisite("B", false);
        c.updatePrerequisite("C", false);
        var result = c.drop("A");
        eq(List.of("B","C"), result.skipped());
        eq(null, result.promoted());
        rejects(UnsupportedOperationException.class, () -> result.skipped().clear());
        state(c, Set.of());
        eq(1, c.snapshot().seatsAvailable());
    }

    @Test
    void invalidRequests() {
        var c = course(1,"A","B");
        for (String id : new String[]{null,""," "," A","B\t"}) {
            eq(Outcome.INVALID_LEARNER, c.enroll(id).outcome());
            eq(Outcome.INVALID_LEARNER, c.drop(id).outcome());
        }
        eq(Outcome.UNKNOWN_LEARNER, c.enroll("a").outcome());
        eq(Outcome.UNKNOWN_LEARNER, c.drop("a").outcome());
        rejects(IllegalArgumentException.class, () -> c.updatePrerequisite("Z", true));
        rejects(IllegalArgumentException.class, () -> course(0));
        rejects(IllegalArgumentException.class, () -> new CourseWaitlist(1, null));
        rejects(IllegalArgumentException.class, () -> new CourseWaitlist(1, Map.of("", true)));
        rejects(IllegalArgumentException.class, () -> new CourseWaitlist(1, Collections.singletonMap("A", null)));
        state(c, Set.of("A"), "B");
    }

    @Test
    void isolation() {
        var roster = new HashMap<>(Map.of("A",true,"B",true));
        var c = new CourseWaitlist(1, roster);
        roster.clear();
        c.enroll("A");
        c.enroll("B");
        var before = c.snapshot();
        c.drop("A");
        eq(Set.of("A"), before.enrolled());
        eq(List.of("B"), before.waitlist());
        rejects(UnsupportedOperationException.class, () -> before.waitlist().clear());
        rejects(UnsupportedOperationException.class, () -> before.enrolled().clear());
        state(c, Set.of("B"));
    }

    private static void concurrent(boolean dropping) throws Exception {
        var c = dropping ? course(1,"A","B","C") : course(2);
        var pool = Executors.newFixedThreadPool(8);
        var start = new CyclicBarrier(8);
        var futures = new ArrayList<Future<Result>>();
        try {
            for (String id : List.of("A","B","C","D","A","B","C","D")) {
                futures.add(pool.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return dropping ? c.drop("A") : c.enroll(id);
                }));
            }
            var outcomes = new ArrayList<Outcome>();
            for (var f : futures) outcomes.add(f.get(10, TimeUnit.SECONDS).outcome());
            if (dropping) {
                eq(1, Collections.frequency(outcomes, Outcome.DROPPED));
                eq(7, Collections.frequency(outcomes, Outcome.NOT_ENROLLED));
                state(c, Set.of("B"), "C");
            } else {
                eq(2, Collections.frequency(outcomes, Outcome.ENROLLED));
                eq(2, Collections.frequency(outcomes, Outcome.WAITLISTED));
                var s = c.snapshot();
                eq(2, s.enrolled().size());
                eq(2, s.waitlist().size());
                var all = new HashSet<>(s.enrolled());
                all.addAll(s.waitlist());
                eq(Set.of("A","B","C","D"), all);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void concurrentEnrollment() throws Exception {
        for (int i = 0; i < 50; i++) concurrent(false);
    }

    @Test
    void concurrentDrops() throws Exception {
        for (int i = 0; i < 50; i++) concurrent(true);
    }
}
