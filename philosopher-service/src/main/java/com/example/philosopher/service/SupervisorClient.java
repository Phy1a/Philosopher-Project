package com.example.philosopher.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/* HTTP requests to the supervisor-service to get and give back the forks (part 2) */
@Service
public class SupervisorClient {

    private final RestClient restClient;

    private final int philosophersCount;

    public SupervisorClient(RestClient.Builder builder,
                            @Value("${supervisor.url}") String supervisorUrl,
                            @Value("${philosophers.count}") int philosophersCount) {
        this.restClient = builder.baseUrl(supervisorUrl).build();
        this.philosophersCount = philosophersCount;
    }

    // Philosopher i uses fork i (left) and fork i+1 (right), the last one shares fork 1 with the first
    public int leftFork(long philosopherId) {
        return (int) philosopherId;
    }

    public int rightFork(long philosopherId) {
        return (int) (philosopherId % philosophersCount) + 1;
    }

    // Blocks until the philosopher holds both forks.
    // Naive version: it keeps the left fork while waiting for the right one, so if every
    // philosopher takes his left fork at the same time, nobody can ever eat (deadlock)
    public void takeForks(long philosopherId) throws InterruptedException {
        takeFork(leftFork(philosopherId), philosopherId);
        takeFork(rightFork(philosopherId), philosopherId);
    }

    public void releaseForks(long philosopherId) {
        releaseFork(leftFork(philosopherId), philosopherId);
        releaseFork(rightFork(philosopherId), philosopherId);
    }

    // As asked in the subject: first ask if the fork is free, then ask for it
    private void takeFork(int forkId, long philosopherId) throws InterruptedException {
        while (true) {
            try {
                Boolean available = restClient.get()
                    .uri("/forks/{forkId}/available", forkId)
                    .retrieve()
                    .body(Boolean.class);

                // this synthax prevent an error in case of (available = null)
                if (Boolean.TRUE.equals(available)) {
                    Boolean taken = restClient.post()
                        .uri("/forks/{forkId}/take/{philosopherId}", forkId, philosopherId)
                        .retrieve()
                        .body(Boolean.class);
                    if (Boolean.TRUE.equals(taken)) {
                        System.out.println("Philosopher " + philosopherId + " took fork " + forkId);
                        return;
                    }
                }
            } catch (RestClientException e) {
                System.out.println("Supervisor unreachable, new try...");
            }
            Thread.sleep(500);
        }
    }

    private void releaseFork(int forkId, long philosopherId) {
        try {
            restClient.post()
                .uri("/forks/{forkId}/release/{philosopherId}", forkId, philosopherId)
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientException e) {
            // the fork stays taken for the supervisor, other philosophers may wait forever
            System.out.println("Supervisor unreachable, fork " + forkId + " not released");
        }
    }
}
