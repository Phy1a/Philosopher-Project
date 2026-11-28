// package com.example.philosopher;

// import org.springframework.boot.CommandLineRunner;


// import org.springframework.web.bind.annotation.RestController;

// import com.example.philosopher.service.PhilosopherIdClient;


// @RestController
// public class PhilosopherCtrl  implements CommandLineRunner {
    
//     private final PhilosopherIdClient philosopherIdClient;
//     private final Philosopher myPhilosopher = new Philosopher(Philosopher.State.THINKING);

//     // Spring boot attribute the PhilosopherIdRegistry service it created to this.idRegistry
//     public PhilosopherCtrl(PhilosopherIdClient philosopherIdClient) {
//         this.philosopherIdClient = philosopherIdClient;
//     }

//     //TO DO : make sure monitor-service is initialized first
//     // Start a philosopher once Spring Boot App is ready
//     @Override
//     public void run(String ... args) throws Exception {
//         myPhilosopher.setId(philosopherIdClient.requestNewId());

//     }
// }

