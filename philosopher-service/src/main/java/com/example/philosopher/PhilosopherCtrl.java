package com.example.philosopher;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.philosopher.service.PhilosopherIdClient;


@RestController
public class PhilosopherCtrl {
    
    private final PhilosopherIdClient philosopherIdClient;

    // Spring boot attribute the PhilosopherIdRegistry service it created to this.idRegistry
    public PhilosopherCtrl(PhilosopherIdClient philosopherIdClient) {
        this.philosopherIdClient = philosopherIdClient;
    }

    @GetMapping("/hello")
    public String hello() {
        Philosopher test = new Philosopher();
        //test.setId(philosopherIdClient.requestNewId());
        return "Hello World! \n";
    }

    
}

