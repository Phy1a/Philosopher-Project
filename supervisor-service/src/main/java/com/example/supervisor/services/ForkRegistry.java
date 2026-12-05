package com.example.supervisor.services;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// Naive supervisor (part 2): it only knows who holds each fork.
// On purpose there is no global control: it does not check if a philosopher
// already has the other fork, nor who releases a fork, and nothing is locked
@Service
public class ForkRegistry {

    private final int forksCount;

    // fork id -> id of the philosopher holding it (no entry = fork is free)
    private final Map<Integer, Integer> owners = new HashMap<>();

    // dynamic value injected from application.propertied
    public ForkRegistry(@Value("${forks.count}") int forksCount) {
        this.forksCount = forksCount;
    }

    public boolean isValidFork(int forkId) {
        return forkId >= 1 && forkId <= forksCount;
    }

    public synchronized boolean isAvailable(int forkId) {
        return isValidFork(forkId) && !owners.containsKey(forkId);
    }

    /* NAIVE VERSION METHOD : see the associated git branch to run their test

    Gives the fork if it is free. The check and the put are not atomic:
    two requests handled at the same time can both see the fork as free (see testConcurrentForkAcquisition)
    public boolean take(int forkId, Integer philosopherId) {
        if (!isAvailable(forkId)) {
            return false;
        }
        owners.put(forkId, philosopherId);
        return true;
    }

    // Accepts the release without checking that the caller really holds the fork
    public void release(int forkId, Integer philosopherId) {
        owners.remove(forkId);
    }

    */ 

    public synchronized Map<Integer, Integer> getOwners() {
        return new HashMap<>(owners);
    }

    // Philosopher i uses fork i (left) and fork i+1 (right), the last one shares fork 1 with the first
    private int leftFork(Integer philosopherId) {
        return (int) philosopherId;
    }

    // we suppose there is a 1 fork per philosopher ration
    private int rightFork(Integer philosopherId) {
        return (int) (philosopherId % forksCount) + 1;
    }

    public synchronized boolean takeBothForks(Integer philosopherId){

        // check if philosopher id is attributed
        int leftFork = leftFork(philosopherId);
        int rightFork = rightFork(philosopherId);

        if (isAvailable(leftFork) && isAvailable(rightFork)){
            owners.put(leftFork, philosopherId);
            owners.put(rightFork, philosopherId);
            return true;
        }
        else{
            return false;
        }
    }

    public synchronized boolean releaseBothForks(Integer philosopherId){

        // basic check if philosopher id is attributed, will be handled through the monitor later on
        if (philosopherId < 1 || philosopherId > forksCount) {
            return false;
        }

        int leftFork = leftFork(philosopherId);
        int rightFork = rightFork(philosopherId);

        // Avoids exception if the fork is empty and return null
        if (Objects.equals(owners.get(leftFork), philosopherId)
        && Objects.equals(owners.get(rightFork), philosopherId)) {
            owners.remove(leftFork);
            owners.remove(rightFork);
            return true;
        }
        else{
            return false;
        }
    }
}
