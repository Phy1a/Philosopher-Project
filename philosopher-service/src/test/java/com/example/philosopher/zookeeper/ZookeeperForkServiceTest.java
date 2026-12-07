package com.example.philosopher.zookeeper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;

import org.apache.curator.test.TestingServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

// A real ZooKeeper server is started inside the test (TestingServer), no Docker needed
@DisplayName("ZooKeeper Fork Service Tests")
public class ZookeeperForkServiceTest {
    private static final int N = 5;

    private TestingServer zookeeper;
    private final List<ZookeeperForkService> philosophers = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        zookeeper = new TestingServer();
    }

    @AfterEach
    void tearDown() throws Exception {
        for (ZookeeperForkService philosopher : philosophers) {
            philosopher.stop();
        }
        zookeeper.close();
    }

    private ZookeeperForkService startPhilosopher(int id) {
        ZookeeperForkService philosopher = new ZookeeperForkService(zookeeper.getConnectString(), N);
        philosopher.start(id);
        philosophers.add(philosopher);
        return philosopher;
    }

    private Thread hungryThread(ZookeeperForkService philosopher, int id) {
        Thread hungry = new Thread(() -> {
            try {
                philosopher.takeForks(id);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        hungry.start();
        return hungry;
    }

    @Test
    void testNeighbourWaitsUntilRelease() throws Exception {
        ZookeeperForkService p2 = startPhilosopher(2);
        ZookeeperForkService p3 = startPhilosopher(3);
        p2.takeForks(2);

        // philosopher 3 needs fork 3, held by philosopher 2
        Thread hungry = hungryThread(p3, 3);
        hungry.join(1000);
        assertTrue(hungry.isAlive(), "Philosopher 3 must wait for fork 3");

        p2.releaseForks(2);
        hungry.join(5000);
        assertFalse(hungry.isAlive(), "Philosopher 3 should eat once fork 3 is released");
    }

    @Test
    void testNonNeighboursEatTogether() throws Exception {
        // philosophers 1 (forks 1, 2) and 3 (forks 3, 4) share nothing
        ZookeeperForkService p1 = startPhilosopher(1);
        ZookeeperForkService p3 = startPhilosopher(3);
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            p1.takeForks(1);
            p3.takeForks(3);
        });
    }

    @Test
    void testCrashFreesForks() throws Exception {
        ZookeeperForkService p2 = startPhilosopher(2);
        ZookeeperForkService p3 = startPhilosopher(3);
        p2.takeForks(2);
        Thread hungry = hungryThread(p3, 3);

        // philosopher 2 "crashes" while eating: his session ends without releasing the forks
        p2.stop();
        hungry.join(5000);
        assertFalse(hungry.isAlive(), "ZooKeeper should free the forks of a crashed philosopher");
    }

    @Test
    void testFiveDinersNoSharedForkNoDeadlock() {
        // each slot counts the philosophers using a fork at the same time, it must never go above 1
        AtomicIntegerArray forkUsers = new AtomicIntegerArray(N + 1);
        AtomicInteger violations = new AtomicInteger();
        AtomicInteger meals = new AtomicInteger();

        assertTimeoutPreemptively(Duration.ofSeconds(60), () -> {
            List<Thread> diners = new ArrayList<>();
            for (int id = 1; id <= N; id++) {
                int me = id;
                ZookeeperForkService philosopher = startPhilosopher(me);
                Thread diner = new Thread(() -> {
                    int left = me;
                    int right = (me % N) + 1;
                    try {
                        for (int meal = 0; meal < 10; meal++) {
                            philosopher.takeForks(me);
                            int leftUsers = forkUsers.incrementAndGet(left);
                            int rightUsers = forkUsers.incrementAndGet(right);
                            if (leftUsers > 1 || rightUsers > 1) {
                                violations.incrementAndGet();
                            }
                            Thread.sleep(5);
                            forkUsers.decrementAndGet(left);
                            forkUsers.decrementAndGet(right);
                            philosopher.releaseForks(me);
                            meals.incrementAndGet();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
                diners.add(diner);
            }
            // everybody starts at the same time, the worst case for a deadlock
            for (Thread diner : diners) {
                diner.start();
            }
            for (Thread diner : diners) {
                diner.join();
            }
        });

        assertEquals(0, violations.get(), "A fork was used by two philosophers at the same time");
        assertEquals(5 * 10, meals.get(), "Every philosopher should have eaten all his meals");
    }
}
