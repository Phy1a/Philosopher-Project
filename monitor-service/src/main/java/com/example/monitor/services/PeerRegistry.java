package com.example.monitor.services;

import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

// Directory of the philosophers addresses. In part 3.3 there is no supervisor,
// the philosophers talk to each other directly, so each one needs to know where the others are.
// The monitor only stores the addresses, it never takes part in the fork attribution
@Service
public class PeerRegistry {

    // philosopher id -> url
    private final Map<Long, String> peers = new TreeMap<>();

    // A philosopher restarted with the same id simply replaces its old address
    public synchronized void register(long id, String url) {
        peers.put(id, url);
    }

    public synchronized void unregister(long id) {
        peers.remove(id);
    }

    public synchronized Map<Long, String> getPeers() {
        return new TreeMap<>(peers);
    }
}
