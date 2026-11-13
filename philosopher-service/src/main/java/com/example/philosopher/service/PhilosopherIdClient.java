package com.example.philosopher.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
/* This class is responsable for the data exchanges between our two modules */
public class PhilosopherIdClient {

    private final RestClient restClient;

    public PhilosopherIdClient(RestClient.Builder builder) {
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
}