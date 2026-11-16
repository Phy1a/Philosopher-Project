package com.example.philosopher;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.philosopher.service.PhilosopherIdClient;


@RestController
public class PhilosopherCtrl {
    
    private final PhilosopherIdClient philosopherIdClient;
    private Philosopher myPhilosopher;

    // Spring boot attribute the PhilosopherIdRegistry service it created to this.idRegistry
    public PhilosopherCtrl(PhilosopherIdClient philosopherIdClient) {
        this.philosopherIdClient = philosopherIdClient;
    }

    // Test
    @GetMapping("/hello")
    public String hello() {
        return "Hello World! \n";
    }

    //TO DO : make sure monitor-service is initialized first
    // Start a philosopher once Spring Boot App is ready
    @EventListener(ApplicationReadyEvent.class)
    public void startPhilosopher() {
        this.myPhilosopher = new Philosopher(Philosopher.State.THINKING);
        myPhilosopher.setId(philosopherIdClient.requestNewId());
    }
    
}

