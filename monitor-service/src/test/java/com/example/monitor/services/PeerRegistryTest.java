package com.example.monitor.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Peer Registry Tests")
public class PeerRegistryTest {
    private PeerRegistry peerRegistry;

    @BeforeEach
    void setUp() {
        peerRegistry = new PeerRegistry();
    }

    @Test
    void testRegisterPeers(){
        peerRegistry.register(1, "http://localhost:8080");
        peerRegistry.register(2, "http://localhost:8082");

        assertEquals(2, peerRegistry.getPeers().size());
        assertEquals("http://localhost:8082", peerRegistry.getPeers().get(2L));
    }

    @Test
    void testRegisterTwiceReplacesUrl(){
        peerRegistry.register(1, "http://localhost:8080");
        peerRegistry.register(1, "http://localhost:9000");

        assertEquals(1, peerRegistry.getPeers().size(), "A philosopher should only have one address");
        assertEquals("http://localhost:9000", peerRegistry.getPeers().get(1L));
    }

    @Test
    void testUnregister(){
        peerRegistry.register(1, "http://localhost:8080");
        peerRegistry.unregister(1);

        assertFalse(peerRegistry.getPeers().containsKey(1L));
    }
}
