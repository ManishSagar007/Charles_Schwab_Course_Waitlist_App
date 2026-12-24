package org.example.waitlist.model;

import java.util.List;

/** promoted is null when nobody received a seat. */
public record Result(Outcome outcome, String promoted, List<String> skipped) {
    public Result {
        skipped = List.copyOf(skipped);
    }

    public Result(Outcome outcome) {
        this(outcome, null, List.of());
    }
}
