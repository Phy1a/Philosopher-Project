package com.example.philosopher.distributed.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import com.example.philosopher.Philosopher;
import com.example.philosopher.distributed.clients.DistributedClient;
import com.example.philosopher.distributed.models.AckMessage;
import com.example.philosopher.distributed.models.DoneMessage;
import com.example.philosopher.distributed.models.ForkToken;
import com.example.philosopher.distributed.models.RequestMessage;
import com.example.philosopher.distributed.models.TokenMessage;
import com.example.philosopher.service.PhilosopherClient;

// Integration and concurrency test (parts 4.2 and 4.3): 5 real DistributedForkService work together.
// Only the network is replaced: a message to an url is given directly to the matching service.
@DisplayName("Token Protocol Integration Tests")
public class TokenProtocolIntegrationTest {
    private static final int N = 5;
    private static final int MEALS = 10;

    private final Map<String, DistributedForkService> services = new HashMap<>();
    private final List<DistributedForkRegistry> registries = new ArrayList<>();
    private final List<ScheduledExecutorService> senders = new ArrayList<>();

    // the "network": delivers each message to the philosopher behind the url
    private class InMemoryClient extends DistributedClient {
        InMemoryClient() {
            super(RestClient.builder());
        }

        @Override
        public void sendRequest(String url, RequestMessage message) {
            services.get(url).receiveRequest(message);
        }

        @Override
        public void sendToken(String url, TokenMessage message) {
            services.get(url).receiveToken(message);
        }

        @Override
        public void sendDone(String url, DoneMessage message) {
            services.get(url).receiveDone(message);
        }

        @Override
        public void sendAck(String url, AckMessage message) {
            services.get(url).receiveAck(message);
        }
    }

    @AfterEach
    void tearDown() {
        for (ScheduledExecutorService sender : senders) {
            sender.shutdownNow();
        }
    }

    @Test
    void testFivePhilosophersEatingAtTheSameTime() {
        PhilosopherClient directory = mock(PhilosopherClient.class);
        Map<Long, String> peers = new HashMap<>();
        for (long id = 1; id <= N; id++) {
            peers.put(id, "philosopher-" + id);
        }
        when(directory.getPeers()).thenReturn(peers);

        // every philosopher starts with the token of his own fork
        InMemoryClient network = new InMemoryClient();
        for (int id = 1; id <= N; id++) {
            DistributedForkRegistry registry = new DistributedForkRegistry();
            ScheduledExecutorService sender = Executors.newSingleThreadScheduledExecutor();
            DistributedForkService service = new DistributedForkService(registry, network, directory, N, 200, sender);
            Philosopher philosopher = new Philosopher(Philosopher.State.THINKING);
            philosopher.setId(id);
            service.initialize(philosopher);
            services.put("philosopher-" + id, service);
            registries.add(registry);
            senders.add(sender);
        }

        // each slot counts the philosophers using a fork at the same time, it must never go above 1
        AtomicIntegerArray forkUsers = new AtomicIntegerArray(N + 1);
        AtomicInteger violations = new AtomicInteger();
        AtomicInteger[] meals = new AtomicInteger[N + 1];

        assertTimeoutPreemptively(Duration.ofSeconds(60), () -> {
            List<Thread> diners = new ArrayList<>();
            for (int id = 1; id <= N; id++) {
                int me = id;
                meals[me] = new AtomicInteger();
                DistributedForkService service = services.get("philosopher-" + me);
                diners.add(new Thread(() -> {
                    int left = me;
                    int right = (me % N) + 1;
                    try {
                        for (int meal = 0; meal < MEALS; meal++) {
                            service.takeForks(me);
                            int leftUsers = forkUsers.incrementAndGet(left);
                            int rightUsers = forkUsers.incrementAndGet(right);
                            if (leftUsers > 1 || rightUsers > 1) {
                                violations.incrementAndGet();
                            }
                            Thread.sleep(5);
                            forkUsers.decrementAndGet(left);
                            forkUsers.decrementAndGet(right);
                            service.releaseForks(me);
                            meals[me].incrementAndGet();
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }));
            }
            // everybody is hungry at the same time, the worst case for a deadlock
            for (Thread diner : diners) {
                diner.start();
            }
            for (Thread diner : diners) {
                diner.join();
            }
        });

        assertEquals(0, violations.get(), "A fork was used by two philosophers at the same time");
        for (int id = 1; id <= N; id++) {
            assertEquals(MEALS, meals[id].get(), "Philosopher " + id + " did not eat all his meals (famine)");
        }

        // once the last messages are delivered, each token exists exactly once
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> {
            while (countTokens() != N) {
                Thread.sleep(50);
            }
        });
        for (int fork = 1; fork <= N; fork++) {
            int holders = 0;
            for (DistributedForkRegistry registry : registries) {
                if (registry.getTokens().contains(new ForkToken(fork))) {
                    holders++;
                }
            }
            assertEquals(1, holders, "The token of fork " + fork + " should exist exactly once");
        }
    }

    private int countTokens() {
        int total = 0;
        for (DistributedForkRegistry registry : registries) {
            total += registry.getTokensCount();
        }
        return total;
    }
}
