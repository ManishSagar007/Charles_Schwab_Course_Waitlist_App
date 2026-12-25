package org.example.waitlist.service;

import org.example.waitlist.model.Outcome;
import org.example.waitlist.model.Result;
import org.example.waitlist.model.Snapshot;
import java.util.*;

/** One course offering. All mutable state is guarded by this instance's monitor. */
public final class CourseWaitlist {
    private final int capacity;
    private final LearnerRoster roster;
    private final Set<String> enrolled = new HashSet<>();
    private final LinkedHashSet<String> waiting = new LinkedHashSet<>();

    public CourseWaitlist(int capacity, Map<String, Boolean> prerequisites) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Provide positive capacity");
        }
        this.capacity = capacity;
        this.roster = new LearnerRoster(prerequisites);
    }

    public synchronized Result registerLearner(String id, boolean completed) {
        return new Result(roster.register(id, completed));
    }

    public synchronized Result enroll(String id) {
        Outcome error = roster.validate(id);
        if (error != null) return new Result(error);
        if (enrolled.contains(id)) return new Result(Outcome.ALREADY_ENROLLED);
        if (waiting.contains(id)) return new Result(Outcome.ALREADY_WAITLISTED);
        if (!roster.isEligible(id)) return new Result(Outcome.PREREQUISITE_NOT_MET);

        if (enrolled.size() < capacity) {
            enrolled.add(id);
            return new Result(Outcome.ENROLLED);
        }
        waiting.add(id);
        return new Result(Outcome.WAITLISTED);
    }

    public synchronized Result drop(String id) {
        Outcome error = roster.validate(id);
        if (error != null) return new Result(error);
        if (!enrolled.remove(id)) return new Result(Outcome.NOT_ENROLLED);

        List<String> skipped = new ArrayList<>();
        // Consume only the prefix through the first eligible learner.
        Iterator<String> queue = waiting.iterator();
        while (queue.hasNext()) {
            String next = queue.next();
            queue.remove();
            if (roster.isEligible(next)) {
                enrolled.add(next);
                return new Result(Outcome.DROPPED, next, skipped);
            }
            skipped.add(next);
        }
        return new Result(Outcome.DROPPED, null, skipped);
    }

    /** Trusted roster change. Recheck waiting learners only when considering promotion. */
    public synchronized Result updatePrerequisite(String id, boolean completed) {
        return new Result(roster.update(id, completed));
    }

    public synchronized Snapshot snapshot() {
        return new Snapshot(capacity, enrolled, new ArrayList<>(waiting));
    }
}
