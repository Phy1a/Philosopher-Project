package com.example.philosopher.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/* HTTP requests to the supervisor-service to get and give back the forks (part 2) */
@Service
public class SupervisorClient {

    private final RestClient restClient;

    public SupervisorClient(RestClient.Builder builder,
                            @Value("${supervisor.url}") String supervisorUrl,
                            @Value("${philosophers.count}") int philosophersCount) {
        this.restClient = builder.baseUrl(supervisorUrl).build();
    }

    // With the secure version, it is now the supervisor that check for the availbilty of both forks
    public void takeForks( Integer philosopherId) throws InterruptedException {
        while (true) {
            try {
                Boolean taken = restClient.post()
                    .uri("/forks/take-both/{philosopherId}", philosopherId)
                    .retrieve()
                    .body(Boolean.class);
                if (Boolean.TRUE.equals(taken)) {
                    System.out.println("Philosopher " + philosopherId + " took both his forks");
                    return;
                }

            } catch (RestClientException e) {
                System.out.println("Supervisor request failed: " + e.getMessage());
            }
            Thread.sleep(500);
        }
    }

    public void releaseForks(Integer philosopherId) {
        try {
            restClient.post()
                .uri("/forks/release-both/{philosopherId}", philosopherId)
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientException e) {
            // the fork stays taken for the supervisor, other philosophers may wait forever
            System.out.println("Supervisor request failed :"+ e.getMessage() +"\n, philosopher's " + philosopherId + "forks not released");
        }
    }
}
