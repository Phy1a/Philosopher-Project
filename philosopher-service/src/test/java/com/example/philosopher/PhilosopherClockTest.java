package com.example.philosopher;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Philosopher Lamport Clock Tests")
public class PhilosopherClockTest {
    private Philosopher philosopher;

    @BeforeEach
    void setUp() {
        philosopher = new Philosopher(Philosopher.State.THINKING);
    }

    @Test
    void testReceiveBiggerClock(){
        philosopher.incrementClock();                  // local clock = 1
        assertEquals(11, philosopher.updateClock(10), "The clock should jump after the received clock");
    }

    @Test
    void testReceiveSmallerClock(){
        for (int i = 0; i < 5; i++) {
            philosopher.incrementClock();              // local clock = 5
        }
        assertEquals(6, philosopher.updateClock(2), "An old clock should only increment the local one");
    }

    @Test
    void testConcurrentUpdates() throws InterruptedException{
        // the loop thread and an HTTP thread change the clock at the same time
        Thread loop = new Thread(() -> {
            for (int i = 0; i < 1000; i++) {
                philosopher.incrementClock();
            }
        });
        Thread http = new Thread(() -> {
            for (int i = 0; i < 1000; i++) {
                philosopher.updateClock(0);
            }
        });
        loop.start();
        http.start();
        loop.join();
        http.join();

        assertEquals(2000, philosopher.getClock(), "No increment should be lost");
    }
}
