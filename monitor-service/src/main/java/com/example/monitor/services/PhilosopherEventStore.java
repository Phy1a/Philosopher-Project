package com.example.monitor.services;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

import com.example.monitor.models.PhilosopherEvent;

// Keeps every event received from the philosophers so the monitor can rebuild the history
@Service
public class PhilosopherEventStore {

    private final List<PhilosopherEvent> events = new ArrayList<>();

    // synchronized because Spring handles each HTTP request in its own thread,
    // so several philosophers can add an event at the same time
    public synchronized void addEvent(PhilosopherEvent event) {
        events.add(event);
    }

    // Each clock is local to one philosopher: sorting by clock then id gives the exact
    // order for a given philosopher, but between two philosophers it is only a convention
    public synchronized List<PhilosopherEvent> getHistory() {
        List<PhilosopherEvent> history = new ArrayList<>(events);
        history.sort(Comparator.comparingLong(PhilosopherEvent::clock)
            .thenComparingLong(PhilosopherEvent::id));
        return history;
    }

    // Current state of each philosopher = its event with the highest clock.
    // We compare clocks instead of keeping the last received event because HTTP
    // requests can arrive out of order
    public synchronized Map<Long, PhilosopherEvent> getCurrentStates() {
        Map<Long, PhilosopherEvent> states = new TreeMap<>();
        for (PhilosopherEvent event : events) {
            PhilosopherEvent known = states.get(event.id());
            if (known == null || event.clock() > known.clock()) {
                states.put(event.id(), event);
            }
        }
        return states;
    }
}
