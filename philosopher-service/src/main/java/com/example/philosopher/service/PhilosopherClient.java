package com.example.philosopher.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.example.philosopher.PeerInfo;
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

    // Part 3.3: gives our address to the monitor so the other philosophers can reach us
    public void registerPeer(long id, String url) {
        try {
            restClient.post().uri("/peers")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new PeerInfo(id, url))
                .retrieve()
                .toBodilessEntity();
        } catch (RestClientException e) {
            System.out.println("Monitor unreachable, address not registered");
        }
    }

    // id -> url of every philosopher known by the monitor (empty map if the monitor is down)
    public Map<Long, String> getPeers() {
        try {
            Map<Long, String> peers = restClient.get().uri("/peers")
                .retrieve()
                .body(new ParameterizedTypeReference<Map<Long, String>>() {});
            return peers != null ? peers : Map.of();
        } catch (RestClientException e) {
            System.out.println("Monitor unreachable, peers list unknown");
            return Map.of();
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