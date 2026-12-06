package com.example.philosopher.distributed.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.example.philosopher.distributed.models.ForkRequest;
import com.example.philosopher.distributed.models.ForkToken;

@DisplayName("Distributed Fork Registry Tests")
public class DistributedForkRegistryTest {
    private DistributedForkRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new DistributedForkRegistry();
        registry.initialize(3);
    }

    @Test
    void testInitialToken(){
        // philosopher 3 starts with the token of fork 3 only
        assertEquals(1, registry.getTokensCount());
        assertTrue(registry.getTokens().contains(new ForkToken(3)));
    }

    @Test
    void testAddTokenTwice(){
        assertTrue(registry.addToken(new ForkToken(4)));
        assertFalse(registry.addToken(new ForkToken(4)), "The same token should not be added twice");
        assertEquals(2, registry.getTokensCount());
    }

    @Test
    void testRemoveMissingToken(){
        assertFalse(registry.removeToken(new ForkToken(1)), "We cannot give a token we do not have");
        assertTrue(registry.removeToken(new ForkToken(3)));
        assertEquals(0, registry.getTokensCount());
    }

    @Test
    void testNoRequest(){
        assertNull(registry.readFirstRequest(), "Without request the first one should be null");
    }

    @Test
    void testRequestsOrder(){
        registry.addRequest(new ForkRequest(2, 7L));
        registry.addRequest(new ForkRequest(4, 5L));
        registry.addRequest(new ForkRequest(1, 7L));

        // smallest clock first, then smallest id
        assertEquals(new ForkRequest(4, 5L), registry.readFirstRequest());
        List<ForkRequest> requests = registry.getRequests();
        assertEquals(new ForkRequest(1, 7L), requests.get(1));
        assertEquals(new ForkRequest(2, 7L), requests.get(2));
    }

    @Test
    void testRemoveRequest(){
        registry.addRequest(new ForkRequest(4, 5L));
        registry.addRequest(new ForkRequest(2, 7L));
        registry.removeRequest(new ForkRequest(4, 5L));

        assertEquals(new ForkRequest(2, 7L), registry.readFirstRequest());
    }

    @Test
    void testConcurrentTokens() throws InterruptedException{
        // two threads receive tokens at the same time (like two HTTP requests)
        Thread thread1 = new Thread(() -> {
            for (int i = 100; i < 600; i++) {
                registry.addToken(new ForkToken(i));
            }
        });
        Thread thread2 = new Thread(() -> {
            for (int i = 100; i < 600; i++) {
                registry.addToken(new ForkToken(i));
            }
        });

        thread1.start();
        thread2.start();
        thread1.join();
        thread2.join();

        // 500 different tokens + the initial one, no token lost or duplicated
        assertEquals(501, registry.getTokensCount());
    }
}
