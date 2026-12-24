package org.example.waitlist.service;

import org.example.waitlist.model.Outcome;
import java.util.HashMap;
import java.util.Map;

/** Private to one course. Access is serialized by CourseWaitlist. */
final class LearnerRoster {
    private final Map<String, Boolean> prerequisites;

    LearnerRoster(Map<String, Boolean> prerequisites) {
        if (prerequisites == null) throw new IllegalArgumentException("Provide a roster");
        this.prerequisites = new HashMap<>(prerequisites);
        this.prerequisites.forEach((id, completed) -> {
            if (!validId(id) || completed == null) {
                throw new IllegalArgumentException("Invalid learner ID or missing prerequisite status");
            }
        });
    }

    private static boolean validId(String id) {
        return id != null && !id.isEmpty() && id.equals(id.strip());
    }

    Outcome validate(String id) {
        if (!validId(id)) return Outcome.INVALID_LEARNER;
        if (!prerequisites.containsKey(id)) return Outcome.UNKNOWN_LEARNER;
        return null;
    }

    boolean isEligible(String id) {
        return prerequisites.get(id);
    }

    void update(String id, boolean completed) {
        if (validate(id) != null) throw new IllegalArgumentException("Expected a known learner");
        prerequisites.put(id, completed);
    }
}
