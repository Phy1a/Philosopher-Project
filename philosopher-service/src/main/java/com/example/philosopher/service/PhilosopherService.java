package com.example.philosopher.service;

import java.util.Random;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import com.example.philosopher.Philosopher;
import com.example.philosopher.PhilosopherEvent;
import com.example.philosopher.PhilosopherEventType;
import com.example.philosopher.distributed.services.DistributedForkService;

@Service
public class PhilosopherService {

    private final PhilosopherClient philosopherClient;

    private final ApplicationEventPublisher publisher;

    private final SupervisorClient supervisorClient;

    private final String philosopherUrl;

    private final DistributedForkService distributedForkService;

    // "supervisor" (parts 2 to 3.2) or "tokens" (part 3.3, no supervisor)
    private final boolean tokensMode;

    private final Philosopher philosopher =
        new Philosopher(Philosopher.State.THINKING);

    private final Random random = new Random();

    public PhilosopherService(
        PhilosopherClient philosopherClient,
        ApplicationEventPublisher publisher,
        SupervisorClient supervisorClient,
        @Value("${philosopher.url}") String philosopherUrl,
        DistributedForkService distributedForkService,
        @Value("${forks.mode}") String forksMode
    ) {
        this.philosopherClient = philosopherClient;
        this.publisher = publisher;
        this.supervisorClient = supervisorClient;
        this.philosopherUrl = philosopherUrl;
        this.distributedForkService = distributedForkService;
        this.tokensMode = forksMode.equals("tokens");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startPhilosopher() {

        philosopher.setId(
            philosopherClient.requestNewId()
        );

        // the token of our fork must exist before the others know our address and send us requests
        if (tokensMode) {
            distributedForkService.initialize(philosopher);
        }

        // part 3.3: the other philosophers need our address to send us requests and tokens
        philosopherClient.registerPeer(philosopher.getId(), philosopherUrl);

        runPhilosopher();
    }

    private void sendPhilosopherEvent(PhilosopherEventType eventType){
        philosopher.incrementClock();

        PhilosopherEvent event = new PhilosopherEvent(philosopher.getId(),eventType, philosopher.getClock());

        publisher.publishEvent(event);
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
                return;
            }

            while (true) {
                try {

                    // Update philosopher state to the next and publish the matching event
                    switch (philosopher.getState()) {
                        case Philosopher.State.THINKING:
                            philosopher.setState(Philosopher.State.HUNGRY);
                            sendPhilosopherEvent(PhilosopherEventType.HUNGRY);
                            break;
                        case Philosopher.State.HUNGRY:
                            // blocks until both forks are given (by the supervisor or by the other philosophers)
                            if (tokensMode) {
                                distributedForkService.takeForks(philosopher.getId());
                            } else {
                                supervisorClient.takeForks(philosopher.getId());
                            }
                            philosopher.setState(Philosopher.State.EATING);
                            sendPhilosopherEvent(PhilosopherEventType.EATING);
                            break;
                        case Philosopher.State.EATING:
                            if (tokensMode) {
                                distributedForkService.releaseForks(philosopher.getId());
                            } else {
                                supervisorClient.releaseForks(philosopher.getId());
                            }
                            philosopher.setState(Philosopher.State.THINKING);
                            sendPhilosopherEvent(PhilosopherEventType.DONE);
                            break;
                        default:
                            break;
                    }

                    System.out.println(
                        "The philosopher " + philosopher.getId() + " is "+ philosopher.getState().toString().toLowerCase() + ". [Clock: "
                        + philosopher.getClock() + "]"
                    );

                    if (philosopher.getState() != Philosopher.State.HUNGRY){
                        // wait for 2 to 5 seconds
                        Thread.sleep(random.nextInt(3000) + 2000);
                    }


                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }).start();
    }
}
