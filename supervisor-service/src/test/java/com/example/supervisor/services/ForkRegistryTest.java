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
@DisplayName("Naive and Secured Fork Registry Tests")
public class ForkRegistryTest {
    private static final int N = 5;
    private ForkRegistry forkRegistry;

    @BeforeEach
    void setUp() {
        forkRegistry = new ForkRegistry(N);
    }

    @Test
    void testTakeFreeFork(){
        assertTrue(forkRegistry.take(1, 1), "A free fork should be given");
        assertFalse(forkRegistry.isAvailable(1), "A taken fork should not be available");
    }

    @Test
    void testTakeTakenFork(){
        forkRegistry.take(1, 1);
        assertFalse(forkRegistry.take(1, 2), "A fork already taken should be refused");
    }

    @Test
    void testReleaseFork(){
        forkRegistry.take(1, 1);
        forkRegistry.release(1, 1);
        assertTrue(forkRegistry.isAvailable(1), "A released fork should be available again");
    }

    @Test
    void testInvalidFork(){
        assertFalse(forkRegistry.take(0, 1), "Fork 0 does not exist");
        assertFalse(forkRegistry.take(N + 1, 1), "Fork N+1 does not exist");
    }

    @Test
    void testFlawDeadlock(){
        // Every philosopher i takes his left fork i at the same time
        for (int i = 1; i <= N; i++) {
            assertTrue(forkRegistry.take(i, i));
        }
        // Now each one waits for his right fork, held by his neighbour: nobody can eat
        for (int i = 1; i <= N; i++) {
            int rightFork = (i % N) + 1;
            assertFalse(forkRegistry.isAvailable(rightFork),
                "Philosopher " + i + " waits for fork " + rightFork + " forever: deadlock");
        }
    }

    @Test
    void testFlawReleaseByAnotherPhilosopher(){
        forkRegistry.take(1, 1);
        // Philosopher 2 releases a fork he does not hold, the supervisor accepts it
        forkRegistry.release(1, 2);
        // So philosopher 3 can take it while philosopher 1 is still eating with it
        assertTrue(forkRegistry.take(1, 3),
            "Flaw: the fork is now used by two philosophers at the same time");
    }

    @Test
    void testFlawNoGlobalControl(){
        // Philosopher 1 can take forks that are not his and keep as many as he wants
        assertTrue(forkRegistry.take(3, 1));
        assertTrue(forkRegistry.take(4, 1));
        assertTrue(forkRegistry.take(5, 1));
        assertEquals(3, forkRegistry.getOwners().size(),
            "Flaw: one philosopher holds 3 forks and blocks his neighbours");
    }

    @Test
    void testFlawHoldOneForkWhileWaiting(){
        // Philosopher 1 got his left fork, but his right fork (2) is taken by philosopher 2
        forkRegistry.take(2, 2);
        forkRegistry.take(1, 1);
        // Philosopher 1 cannot eat but still keeps fork 1: philosopher 5 (forks 5 and 1) is blocked too
        assertFalse(forkRegistry.isAvailable(1),
            "Flaw: a waiting philosopher blocks a fork he cannot use");
    }


    @RepeatedTest(100)
    void testConcurrentForkAcquisition() throws InterruptedException{
        CountDownLatch latch = new CountDownLatch(1);

        // This integer type is suitable for acces in different threads
        AtomicInteger count = new AtomicInteger(0);

        Thread thread1 = new Thread(() -> {
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        
        if(forkRegistry.take(1, 1))
            count.incrementAndGet();
        });

        Thread thread2 = new Thread(() -> {
        try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        if(forkRegistry.take(1, 5))
            count.incrementAndGet();
        });

        thread1.start();
        thread2.start();

        // Realese both thread simultaneously
        latch.countDown();

        //Wait for the threads to end
        thread1.join();
        thread2.join();

        assertEquals(1, count.get(), "Only one philosopher shoud have take the fork");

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


