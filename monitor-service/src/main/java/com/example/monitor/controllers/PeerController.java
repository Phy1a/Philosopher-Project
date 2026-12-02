package com.example.monitor.controllers;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.example.monitor.models.PeerInfo;
import com.example.monitor.services.PeerRegistry;

@RestController
public class PeerController {

    private final PeerRegistry peerRegistry;

    public PeerController(PeerRegistry peerRegistry) {
        this.peerRegistry = peerRegistry;
    }

    @PostMapping("/peers")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void register(@RequestBody PeerInfo peer) {
        peerRegistry.register(peer.id(), peer.url());
    }

    @DeleteMapping("/peers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unregister(@PathVariable long id) {
        peerRegistry.unregister(id);
    }

    // id -> url of every known philosopher
    @GetMapping("/peers")
    public Map<Long, String> getPeers() {
        return peerRegistry.getPeers();
    }
}
