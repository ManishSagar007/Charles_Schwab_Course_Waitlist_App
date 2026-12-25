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
        return id != null && id.matches("[A-Za-z0-9_-][A-Za-z0-9_.-]{0,63}");
    }

    Outcome validate(String id) {
        if (!validId(id)) return Outcome.INVALID_LEARNER;
        if (!prerequisites.containsKey(id)) return Outcome.UNKNOWN_LEARNER;
        return null;
    }

    boolean isEligible(String id) {
        return prerequisites.get(id);
    }

    Outcome register(String id, boolean completed) {
        if (!validId(id)) return Outcome.INVALID_LEARNER;
        return prerequisites.putIfAbsent(id, completed) == null
                ? Outcome.LEARNER_REGISTERED : Outcome.LEARNER_ALREADY_EXISTS;
    }

    Outcome update(String id, boolean completed) {
        Outcome failure = validate(id);
        if (failure != null) return failure;
        prerequisites.put(id, completed);
        return Outcome.PREREQUISITE_UPDATED;
    }
}
