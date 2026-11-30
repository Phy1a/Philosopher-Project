package com.example.philosopher.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.example.philosopher.PhilosopherEvent;

@Service
/* This class is responsable for the HTTP requests between our two modules */
public class PhilosopherClient {

    private final RestClient restClient;

    // The monitor url comes from application.properties instead of being hard coded
    public PhilosopherClient(RestClient.Builder builder, @Value("${monitor.url}") String monitorUrl) {
        this.restClient = builder
            .baseUrl(monitorUrl)
            .build();
    }

    // Without an id the philosopher cannot start, so we retry until the monitor answers
    // (useful when the philosopher is launched before the monitor)
    public Integer requestNewId() {
        while (true) {
            try {
                return restClient.post()
                    .uri("/get-new-philosopher-id")
                    .retrieve()
                    .body(Integer.class);
            } catch (RestClientException e) {
                System.out.println("Monitor unreachable, new try in 2 seconds...");
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted while waiting for an id", ie);
                }
            }
        }
    }

    @EventListener
    public void handleEvent(PhilosopherEvent event) {
        System.out.println("Philosopher "+ event.id() + " Event : " + event.type().toString());
        // The event is sent from the philosopher's loop thread: if the monitor is down,
        // an uncaught exception would kill the loop, so we only log the lost event
        try {
            restClient.post().uri("/events")
            .contentType(MediaType.APPLICATION_JSON)
            .body(event)
            .retrieve()
            .toBodilessEntity();
        } catch (RestClientException e) {
            System.out.println("Monitor unreachable, event lost : " + event.type() + " [Clock: " + event.clock() + "]");
        }
    }
}