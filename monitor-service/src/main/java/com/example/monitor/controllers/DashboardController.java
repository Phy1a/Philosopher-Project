package com.example.monitor.controllers;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.monitor.models.PhilosopherEvent;
import com.example.monitor.services.PhilosopherEventStore;

// Data used by the dashboard page (static/index.html)
@RestController
public class DashboardController {

    private final PhilosopherEventStore eventStore;

    public DashboardController(PhilosopherEventStore eventStore) {
        this.eventStore = eventStore;
    }

    // Last known event of each philosopher, the key is the philosopher id
    @GetMapping("/philosophers")
    public Map<Long, PhilosopherEvent> getPhilosophers() {
        return eventStore.getCurrentStates();
    }
}
