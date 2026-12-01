package com.example.supervisor.controllers;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.supervisor.services.ForkRegistry;

@RestController
public class ForkController {

    private final ForkRegistry forkRegistry;

    public ForkController(ForkRegistry forkRegistry) {
        this.forkRegistry = forkRegistry;
    }

    // Step 1 for the philosopher: ask if the fork is free
    @GetMapping("/forks/{forkId}/available")
    public boolean isAvailable(@PathVariable int forkId) {
        return forkRegistry.isAvailable(forkId);
    }

    // Step 2: ask for the fork, the answer says if it was given
    @PostMapping("/forks/{forkId}/take/{philosopherId}")
    public boolean take(@PathVariable int forkId, @PathVariable long philosopherId) {
        return forkRegistry.take(forkId, philosopherId);
    }

    @PostMapping("/forks/{forkId}/release/{philosopherId}")
    public ResponseEntity<Void> release(@PathVariable int forkId, @PathVariable long philosopherId) {
        if (!forkRegistry.isValidFork(forkId)) {
            return ResponseEntity.notFound().build();
        }
        forkRegistry.release(forkId, philosopherId);
        return ResponseEntity.noContent().build();
    }

    // Who holds what, useful to see a deadlock
    @GetMapping("/forks")
    public Map<Integer, Long> getOwners() {
        return forkRegistry.getOwners();
    }
}
