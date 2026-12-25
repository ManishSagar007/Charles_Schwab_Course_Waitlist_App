package org.example.waitlist;

import org.example.waitlist.model.Outcome;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class WaitlistApplicationTest {
    @Test void startsEmptyAndRespectsCapacity() {
        var c = WaitlistApplication.newCourse(3);
        assertEquals(3, c.snapshot().seatsAvailable());
        assertEquals(Outcome.UNKNOWN_LEARNER, c.enroll("A").outcome());
        assertThrows(IllegalArgumentException.class, () -> WaitlistApplication.newCourse(-1));
    }

    @Test void duplicateCannotChangeEligibility() {
        var c = WaitlistApplication.newCourse(1);
        String id = UUID.randomUUID().toString();
        assertEquals(Outcome.LEARNER_REGISTERED, c.registerLearner(id, false).outcome());
        assertEquals(Outcome.LEARNER_ALREADY_EXISTS, c.registerLearner(id, true).outcome());
        assertEquals(Outcome.PREREQUISITE_NOT_MET, c.enroll(id).outcome());
        assertEquals(Outcome.PREREQUISITE_UPDATED, c.updatePrerequisite(id, true).outcome());
        assertEquals(Outcome.ENROLLED, c.enroll(id).outcome());
    }

    @Test void invalidIdsAreNeverRegistered() {
        var c = WaitlistApplication.newCourse(1);
        for (String id : List.of("", "x/y", " a", "a ", "..", "A".repeat(65))) {
            assertEquals(Outcome.INVALID_LEARNER, c.registerLearner(id, true).outcome());
        }
    }

    @Test void concurrentRegistrationCreatesOneEntry() {
        var c = WaitlistApplication.newCourse(1);
        var calls = IntStream.range(0, 8).mapToObj(i -> CompletableFuture.supplyAsync(
                () -> c.registerLearner("same", true).outcome())).toList();
        var outcomes = calls.stream().map(CompletableFuture::join).toList();
        assertEquals(1, outcomes.stream().filter(o -> o == Outcome.LEARNER_REGISTERED).count());
        assertEquals(7, outcomes.stream().filter(o -> o == Outcome.LEARNER_ALREADY_EXISTS).count());
    }
}
