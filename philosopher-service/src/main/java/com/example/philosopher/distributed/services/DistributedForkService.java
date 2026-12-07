package com.example.philosopher.distributed.services;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import com.example.philosopher.Philosopher;
import com.example.philosopher.distributed.clients.DistributedClient;
import com.example.philosopher.distributed.models.*;
import com.example.philosopher.service.PhilosopherClient;

@Service
public class DistributedForkService {

    private final DistributedForkRegistry registry;
    private final DistributedClient distributedClient;
    private final PhilosopherClient philosopherClient;
    private final int philosophersCount;

    // the same philosopher as in PhilosopherService, so the Lamport clock is shared
    private Philosopher philosopher;

    // while eating, the philosopher keeps his two tokens whatever the requests
    private boolean eating = false;

    public DistributedForkService(
        DistributedForkRegistry registry,
        DistributedClient distributedClient,
        PhilosopherClient philosopherClient,
        @Value("${philosophers.count}") int philosophersCount
    ) {
        this.registry = registry;
        this.distributedClient = distributedClient;
        this.philosopherClient = philosopherClient;
        this.philosophersCount = philosophersCount;
    }

    // called once the philosopher has his id: he starts with the token of his own fork
    public synchronized void initialize(Philosopher philosopher) {
        this.philosopher = philosopher;
        registry.initialize(philosopher.getId());
    }

    // Attribution rule: philosopher i uses fork i and fork i+1 (the last one shares fork 1 with the first)
    private boolean needsFork(int philosopherId, int forkId) {
        int left = philosopherId;
        int right = (philosopherId % philosophersCount) + 1;
        return forkId == left || forkId == right;
    }

    public void receiveRequest(RequestMessage message) {
        List<TokenMessage> tokensToSend;
        long clock;
        synchronized (this) {
            philosopher.updateClock(message.clock());
            registry.addRequest(message.request());
            tokensToSend = chooseTokensToGive();
            clock = philosopher.getClock();
        }
        // the HTTP calls are done outside the lock: if two philosophers were sending to each other
        // while keeping their lock, each one would wait for the other forever
        sendAck(message.request(), clock);
        sendTokens(tokensToSend);
    }

    public void receiveToken(TokenMessage message) {
        // TODO: distributed algorithm
        throw new UnsupportedOperationException();
    }

    // the philosopher has eaten: his request is forgotten and his tokens may now go to someone else
    public void receiveDone(DoneMessage message) {
        List<TokenMessage> tokensToSend;
        synchronized (this) {
            philosopher.updateClock(message.clock());
            registry.removeRequest(message.request());
            tokensToSend = chooseTokensToGive();
        }
        sendTokens(tokensToSend);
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

    // For each token we hold, the oldest request (smallest clock, then smallest id) that needs it wins.
    // We keep it if we are eating with it or if the winner is our own request.
    // Must be called while holding the lock
    private List<TokenMessage> chooseTokensToGive() {
        List<TokenMessage> tokensToSend = new ArrayList<>();
        for (ForkToken token : registry.getTokens()) {
            if (eating && needsFork(philosopher.getId(), token.forkId())) {
                continue;
            }
            ForkRequest winner = null;
            for (ForkRequest request : registry.getRequests()) {
                if (needsFork(request.philosopherId(), token.forkId())) {
                    winner = request;
                    break;
                }
            }
            if (winner == null || winner.philosopherId() == philosopher.getId()) {
                continue;
            }
            // the token leaves now, so it can never be in two places at the same time
            registry.removeToken(token);
            philosopher.incrementClock();
            tokensToSend.add(new TokenMessage(token, winner, philosopher.getId(), philosopher.getClock()));
        }
        return tokensToSend;
    }

    private void sendTokens(List<TokenMessage> tokensToSend) {
        if (tokensToSend.isEmpty()) {
            return;
        }
        Map<Long, String> peers = philosopherClient.getPeers();
        for (TokenMessage message : tokensToSend) {
            String url = peers.get(Long.valueOf(message.request().philosopherId()));
            try {
                if (url == null) {
                    throw new RestClientException("unknown address");
                }
                distributedClient.sendToken(url, message);
                System.out.println("Fork " + message.token().forkId() + " given to philosopher " + message.request().philosopherId());
            } catch (RestClientException e) {
                // the token was not delivered: we keep it, it will be given at the next decision
                synchronized (this) {
                    registry.addToken(message.token());
                }
                System.out.println("Token " + message.token().forkId() + " not delivered, kept : " + e.getMessage());
            }
        }
    }

    // tells the requester that his request is stored here (used for the retransmission)
    private void sendAck(ForkRequest request, long clock) {
        String url = philosopherClient.getPeers().get(Long.valueOf(request.philosopherId()));
        if (url == null) {
            return;
        }
        try {
            distributedClient.sendAck(url, new AckMessage(request, philosopher.getId(), clock));
        } catch (RestClientException e) {
            System.out.println("Ack not delivered to philosopher " + request.philosopherId());
        }
    }
}