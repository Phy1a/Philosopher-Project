package com.example.philosopher.service;

import org.springframework.http.MediaType;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.example.philosopher.PhilosopherEvent;

@Service
/* This class is responsable for the HTTP requests between our two modules */
public class PhilosopherClient {

    private final RestClient restClient;

    public PhilosopherClient(RestClient.Builder builder) {
        this.restClient = builder
            .baseUrl("http://localhost:8081")
            .build();
    }

    public Integer requestNewId() {
        return restClient.post()
            .uri("/get-new-philosopher-id")
            .retrieve()
            .body(Integer.class);
    }

    @EventListener
    public void handleEvent(PhilosopherEvent event) {
        System.out.println("Philosopher "+ event.id() + " Event : " + event.type().toString());
        restClient.post().uri("/events")
        .contentType(MediaType.APPLICATION_JSON)
        .body(event)
        .retrieve()
        .toBodilessEntity();
    }
}