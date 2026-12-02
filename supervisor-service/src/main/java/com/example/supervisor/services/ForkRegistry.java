package com.example.supervisor.services;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// Naive supervisor (part 2): it only knows who holds each fork.
// On purpose there is no global control: it does not check if a philosopher
// already has the other fork, nor who releases a fork, and nothing is locked
@Service
public class ForkRegistry {

    private final int forksCount;

    // fork id -> id of the philosopher holding it (no entry = fork is free)
    private final Map<Integer, Long> owners = new HashMap<>();

    public ForkRegistry(@Value("${forks.count}") int forksCount) {
        this.forksCount = forksCount;
    }

    public boolean isValidFork(int forkId) {
        return forkId >= 1 && forkId <= forksCount;
    }

    public boolean isAvailable(int forkId) {
        return isValidFork(forkId) && !owners.containsKey(forkId);
    }

    // Gives the fork if it is free. The check and the put are not atomic:
    // two requests handled at the same time can both see the fork as free (see testConcurrentForkAcquisition)
    public boolean take(int forkId, long philosopherId) {
        if (!isAvailable(forkId)) {
            return false;
        }
        owners.put(forkId, philosopherId);
        return true;
    }

    // Accepts the release without checking that the caller really holds the fork
    public void release(int forkId, long philosopherId) {
        owners.remove(forkId);
    }

    public Map<Integer, Long> getOwners() {
        return new HashMap<>(owners);
    }
}
