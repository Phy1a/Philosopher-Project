package com.example.philosopher;

import org.springframework.stereotype.Service;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

import com.example.philosopher.service.PhilosopherIdClient;

import java.util.Random;

@Service
public class PhilosopherService {

    private final PhilosopherIdClient philosopherIdClient;

    private final Philosopher philosopher =
        new Philosopher(Philosopher.State.THINKING);

    private final Random random = new Random();

    public PhilosopherService(
        PhilosopherIdClient philosopherIdClient
    ) {
        this.philosopherIdClient = philosopherIdClient;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startPhilosopher() {

        philosopher.setId(
            philosopherIdClient.requestNewId()
        );

        runPhilosopher();
    }

    private void runPhilosopher() {

        System.out.println(
            "Philosopher " + philosopher.getId() + " is launched"
        );

        new Thread(() -> {

            try {
                philosopher.incrementClock();

                System.out.println(
                    "The philosopher " + philosopher.getId() + " is thinking. [Clock: "
                    + philosopher.getClock() + "]"
                );
                
                // wait for 2 to 5 seconds
                Thread.sleep(random.nextInt(3000) + 2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            while (true) {
                try {
                    // Update philosopher state to the next
                    switch (philosopher.getState()) {
                        case Philosopher.State.THINKING:
                            philosopher.setState(Philosopher.State.HUNGRY);
                            break;
                        case Philosopher.State.HUNGRY:
                            philosopher.setState(Philosopher.State.EATING);
                            break;
                        case Philosopher.State.EATING:
                            philosopher.setState(Philosopher.State.THINKING);
                            break;
                        default:
                            break;
                    }

                    philosopher.incrementClock();

                    System.out.println(
                        "The philosopher " + philosopher.getId() + " is "+ philosopher.getState().toString().toLowerCase() + ". [Clock: "
                        + philosopher.getClock() + "]"
                    );

                    if (philosopher.getState() != Philosopher.State.HUNGRY){
                        // wait for 2 to 5 seconds
                        Thread.sleep(random.nextInt(3000) + 2000);
                    }
                    else{
                        Thread.sleep(500);
                    }

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }).start();
    }
}
