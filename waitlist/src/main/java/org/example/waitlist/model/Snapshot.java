package org.example.waitlist.model;

import java.util.List;
import java.util.Set;

public record Snapshot(int capacity, Set<String> enrolled, List<String> waitlist) {
    public Snapshot {
        enrolled = Set.copyOf(enrolled);
        waitlist = List.copyOf(waitlist);
    }

    public int seatsAvailable() {
        return capacity - enrolled.size();
    }
}
