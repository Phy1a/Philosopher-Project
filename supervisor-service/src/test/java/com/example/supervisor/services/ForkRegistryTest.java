package com.example.supervisor.services;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

// The first tests check the basic behaviour, the "Flaw" tests show
// what goes wrong with this naive supervisor (part 2)
@DisplayName("Secured Fork Registry Tests")
public class ForkRegistryTest {
    private static final int N = 5;
    private ForkRegistry forkRegistry;

    @BeforeEach
    void setUp() {
        forkRegistry = new ForkRegistry(N);
    }


    @Test
    void testTakeBothFreeForks(){
        assertEquals(0, forkRegistry.getOwners().size(), "All forks should be free upon initialization");
        forkRegistry.takeBothForks(5);

        // There is only 5 forks so its right fork is the number 1
        assertEquals(5L, forkRegistry.getOwners().get(5), "The fork 5 should be used after attributed to philosopher 5");
        assertEquals(5L, forkRegistry.getOwners().get(1), "The fork 1 should be used after attributed to philosopher 5");
        assertEquals(2, forkRegistry.getOwners().size(), "Only two forks should be used");

    }

    @Test
    void testTakeBothFreeForksInvalidPhilosopher(){
        assertEquals(0, forkRegistry.getOwners().size(), "All forks should be free upon initialization");

        assertFalse(forkRegistry.takeBothForks(6), "The operation should fail since the philosopher id is invalide");
        assertEquals(0, forkRegistry.getOwners().size(), "All forks should be free after failed attribution");

        assertFalse(forkRegistry.takeBothForks(0), "The operation should fail since the philosopher id is invalide");
        assertEquals(0, forkRegistry.getOwners().size(), "All forks should be free after failed attribution");

    }

    @Test
    void testTakeBothWithOneOccupied() {
        assertTrue(forkRegistry.takeBothForks(2));

        // Right fork occupied
        assertFalse(forkRegistry.takeBothForks(1));

        // Left fork occupied
        assertFalse(forkRegistry.takeBothForks(3));

        assertTrue(forkRegistry.isAvailable(1));
        assertTrue(forkRegistry.isAvailable(4));

        assertEquals(2L, forkRegistry.getOwners().get(2));
        assertEquals(2L, forkRegistry.getOwners().get(3));

        assertEquals(2, forkRegistry.getOwners().size());
    }

    @Test
    void testReleaseBothForks(){
        forkRegistry.takeBothForks(2);
        forkRegistry.releaseBothForks(2);
        assertTrue(forkRegistry.isAvailable(2), "Fork 2 should be free after release");
        assertTrue(forkRegistry.isAvailable(3), "Fork 3 should be free after release");
    }

    @Test 
    void testReleaseBothByWrongOwner(){
        forkRegistry.takeBothForks(2);
        assertFalse(forkRegistry.releaseBothForks(1), "Wrong owner, release shoud not succeed");

        assertEquals(2L, forkRegistry.getOwners().get(2));
        assertEquals(2L, forkRegistry.getOwners().get(3));
    }

    @Test
    void testReleaseBothFreeForks(){
        assertFalse(forkRegistry.releaseBothForks(1), "Both fork and already free, release shoud not succeed");
    }

    @RepeatedTest(100)
    void testConcurrentTakeBothForks() throws InterruptedException{
        CountDownLatch latch = new CountDownLatch(1);

        // This integer is suitable for acces in different threads
        AtomicInteger count = new AtomicInteger(0);

        Thread thread1 = new Thread(() -> {
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        
        if(forkRegistry.takeBothForks(1))
            count.incrementAndGet();
        });

        Thread thread2 = new Thread(() -> {
        try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        if(forkRegistry.takeBothForks(2))
            count.incrementAndGet();
        });

        thread1.start();
        thread2.start();

        // Realese both thread simultaneously
        latch.countDown();

        //Wait for the threads to end
        thread1.join();
        thread2.join();

        assertEquals(1, count.get(), "Only one of the neighbours philosophers shoud have take the fork");
    }

    @RepeatedTest(50)
    void testConcurrentIndependentForks() throws InterruptedException{
        CountDownLatch latch = new CountDownLatch(1);

        // This integer is suitable for acces in different threads
        AtomicInteger count = new AtomicInteger(0);

        Thread thread1 = new Thread(() -> {
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        
        if(forkRegistry.takeBothForks(1))
            count.incrementAndGet();
        });

        Thread thread2 = new Thread(() -> {
        try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        if(forkRegistry.takeBothForks(3))
            count.incrementAndGet();
        });

        thread1.start();
        thread2.start();

        // Realese both thread simultaneously
        latch.countDown();

        //Wait for the threads to end
        thread1.join();
        thread2.join();

        assertEquals(2, count.get(), "Both of the non neighbour philosophers shoud have take the fork");
    }
}


