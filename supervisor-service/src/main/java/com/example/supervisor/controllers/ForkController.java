package com.example.supervisor.controllers;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.supervisor.services.ForkRegistry;

@RequestMapping("/forks")
@RestController
public class ForkController {

    private final ForkRegistry forkRegistry;

    public ForkController(ForkRegistry forkRegistry) {
        this.forkRegistry = forkRegistry;
    }

    // Step 1 for the philosopher: ask if the fork is free
    @GetMapping("/{forkId}/available")
    public boolean isAvailable(@PathVariable int forkId) {
        return forkRegistry.isAvailable(forkId);
    }

    // Step 2: ask for both the philosopher's forks, the answer says if it was given
    @PostMapping("/take-both/{philosopherId}")
    public boolean takeBoth(@PathVariable Integer philosopherId) {
        return forkRegistry.takeBothForks(philosopherId);
    }

    // Release both philosopher's forks, return the status
    @PostMapping("/release-both/{philosopherId}")
    public boolean releaseBoth(@PathVariable Integer philosopherId) {
        return forkRegistry.releaseBothForks(philosopherId);
    }

    // Who holds what, useful to see a deadlock
    @GetMapping
    public Map<Integer, Integer> getOwners() {
        return forkRegistry.getOwners();
    }
}
