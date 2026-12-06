package com.example.philosopher.distributed.services;

import org.springframework.stereotype.Service;

import com.example.philosopher.distributed.clients.DistributedClient;
import com.example.philosopher.distributed.models.*;
import com.example.philosopher.service.PhilosopherClient;

@Service
public class DistributedForkService {

    private final DistributedForkRegistry registry;
    private final DistributedClient distributedClient;
    private final PhilosopherClient philosopherClient;

    public DistributedForkService(
        DistributedForkRegistry registry,
        DistributedClient distributedClient,
        PhilosopherClient philosopherClient
    ) {
        this.registry = registry;
        this.distributedClient = distributedClient;
        this.philosopherClient = philosopherClient;
    }

    public void receiveRequest(RequestMessage message) {
        // TODO: distributed algorithm
        throw new UnsupportedOperationException();
    }

    public void receiveToken(TokenMessage message) {
        // TODO: distributed algorithm
        throw new UnsupportedOperationException();
    }

    public void receiveDone(DoneMessage message) {
        // TODO: distributed algorithm
        throw new UnsupportedOperationException();
    }

    public void receiveAck(AckMessage message) {
        // TODO: distributed algorithm
        throw new UnsupportedOperationException();
    }

    public void takeForks(Integer philosopherId)
        throws InterruptedException {
        // TODO: distributed algorithm
        throw new UnsupportedOperationException();
    }

    public void releaseForks(Integer philosopherId) {
        // TODO: distributed algorithm
        throw new UnsupportedOperationException();
    }
}