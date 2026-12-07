package com.example.philosopher.distributed.services;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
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

    // our current request (null when we are not hungry) and who has already received it
    private ForkRequest myRequest;
    private final Set<Integer> acks = new HashSet<>();

    // time we wait for the tokens before sending our request again to the philosophers who did not answer
    private final long retryDelay;

    // Every message leaves through this single thread. Before, a token was sent from inside the
    // HTTP thread that received it: two philosophers could then pass a token back and forth,
    // each call waiting for the next one, until no HTTP thread was left (seen during the tests).
    // With one sending thread, our messages also arrive in the order we sent them.
    private final ScheduledExecutorService sender;

    @Autowired
    public DistributedForkService(
        DistributedForkRegistry registry,
        DistributedClient distributedClient,
        PhilosopherClient philosopherClient,
        @Value("${philosophers.count}") int philosophersCount,
        @Value("${distributed.retry-delay}") long retryDelay
    ) {
        this(registry, distributedClient, philosopherClient, philosophersCount, retryDelay,
            Executors.newSingleThreadScheduledExecutor());
    }

    // used by the tests to wait until the messages are sent
    DistributedForkService(
        DistributedForkRegistry registry,
        DistributedClient distributedClient,
        PhilosopherClient philosopherClient,
        int philosophersCount,
        long retryDelay,
        ScheduledExecutorService sender
    ) {
        this.registry = registry;
        this.distributedClient = distributedClient;
        this.philosopherClient = philosopherClient;
        this.philosophersCount = philosophersCount;
        this.retryDelay = retryDelay;
        this.sender = sender;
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
        ForkRequest request = message.request();
        List<TokenMessage> tokensToSend;
        long clock;
        synchronized (this) {
            philosopher.updateClock(message.clock());
            // a philosopher has only one request at a time: a newer one means the old one is over
            // (useful if his DONE was lost)
            for (ForkRequest known : registry.getRequests()) {
                if (known.philosopherId().equals(request.philosopherId()) && known.timeStamp() < request.timeStamp()) {
                    registry.removeRequest(known);
                }
            }
            registry.addRequest(request);
            tokensToSend = chooseTokensToGive();
            clock = philosopher.getClock();
        }
        sendAck(request, clock);
        sendTokens(tokensToSend);
    }

    public void receiveToken(TokenMessage message) {
        List<TokenMessage> tokensToSend;
        synchronized (this) {
            philosopher.updateClock(message.clock());
            registry.addToken(message.token());
            System.out.println("Philosopher " + philosopher.getId() + " received the token of fork " + message.token().forkId());
            // if an older request needs this token, it leaves again right away
            tokensToSend = chooseTokensToGive();
            // wakes up takeForks, which is waiting for its two tokens
            notifyAll();
        }
        sendTokens(tokensToSend);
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

    public synchronized void receiveAck(AckMessage message) {
        philosopher.updateClock(message.clock());
        // an ack for an old request is useless
        if (message.request().equals(myRequest)) {
            acks.add(message.senderId());
        }
    }

    // Blocks until we hold the tokens of our two forks
    public void takeForks(Integer philosopherId)
        throws InterruptedException {
        ForkRequest request;
        List<TokenMessage> tokensToSend;
        synchronized (this) {
            philosopher.incrementClock();
            request = new ForkRequest(philosopherId, philosopher.getClock());
            myRequest = request;
            acks.clear();
            registry.addRequest(request);
            tokensToSend = chooseTokensToGive();
        }
        sendTokens(tokensToSend);
        broadcastRequest(request);

        while (true) {
            synchronized (this) {
                if (!hasBothTokens()) {
                    wait(retryDelay);
                }
                if (hasBothTokens()) {
                    eating = true;
                    return;
                }
            }
            // still waiting: our request may have been lost, so we send it again
            // (with the same timestamp, so we keep our place in the queue)
            broadcastRequest(request);
        }
    }

    public void releaseForks(Integer philosopherId) {
        ForkRequest request;
        List<TokenMessage> tokensToSend;
        long clock;
        synchronized (this) {
            eating = false;
            request = myRequest;
            myRequest = null;
            if (request != null) {
                registry.removeRequest(request);
            }
            philosopher.incrementClock();
            clock = philosopher.getClock();
            // our tokens go to the oldest requests waiting for them
            tokensToSend = chooseTokensToGive();
        }
        // DONE first: when our neighbour gets the token, he already knows our request is over,
        // otherwise he could think we still need it and send it back
        if (request != null) {
            broadcastDone(request, clock);
        }
        sendTokens(tokensToSend);
    }

    private boolean hasBothTokens() {
        int left = philosopher.getId();
        int right = (philosopher.getId() % philosophersCount) + 1;
        Set<ForkToken> tokens = registry.getTokens();
        return tokens.contains(new ForkToken(left)) && tokens.contains(new ForkToken(right));
    }

    // Sends our request to every philosopher who has not acknowledged it yet
    private void broadcastRequest(ForkRequest request) {
        Set<Integer> alreadyAcked;
        long clock;
        synchronized (this) {
            philosopher.incrementClock();
            clock = philosopher.getClock();
            alreadyAcked = new HashSet<>(acks);
        }
        sender.execute(() -> {
            for (Map.Entry<Long, String> peer : philosopherClient.getPeers().entrySet()) {
                int peerId = peer.getKey().intValue();
                if (peerId == request.philosopherId() || alreadyAcked.contains(peerId)) {
                    continue;
                }
                try {
                    distributedClient.sendRequest(peer.getValue(), new RequestMessage(request, clock));
                } catch (RestClientException e) {
                    System.out.println("Request not delivered to philosopher " + peerId + ", new try later");
                }
            }
        });
    }

    // If a DONE is lost, the other philosopher may send us a token we do not need:
    // we will simply give it to the next request, so nothing is blocked
    private void broadcastDone(ForkRequest request, long clock) {
        sender.execute(() -> {
            for (Map.Entry<Long, String> peer : philosopherClient.getPeers().entrySet()) {
                int peerId = peer.getKey().intValue();
                if (peerId == request.philosopherId()) {
                    continue;
                }
                try {
                    distributedClient.sendDone(peer.getValue(), new DoneMessage(request, clock));
                } catch (RestClientException e) {
                    System.out.println("Done not delivered to philosopher " + peerId);
                }
            }
        });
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
        for (TokenMessage message : tokensToSend) {
            sender.execute(() -> deliverToken(message));
        }
    }

    private void deliverToken(TokenMessage message) {
        String url = philosopherClient.getPeers().get(Long.valueOf(message.request().philosopherId()));
        try {
            if (url == null) {
                throw new RestClientException("unknown address");
            }
            distributedClient.sendToken(url, message);
            System.out.println("Fork " + message.token().forkId() + " given to philosopher " + message.request().philosopherId());
        } catch (RestClientException e) {
            // the token was not delivered: we keep it and decide again a bit later
            synchronized (this) {
                registry.addToken(message.token());
                notifyAll();
            }
            System.out.println("Token " + message.token().forkId() + " not delivered, kept : " + e.getMessage());
            sender.schedule(this::decideAgain, retryDelay, TimeUnit.MILLISECONDS);
        }
    }

    private void decideAgain() {
        List<TokenMessage> tokensToSend;
        synchronized (this) {
            tokensToSend = chooseTokensToGive();
        }
        sendTokens(tokensToSend);
    }

    // tells the requester that his request is stored here (used for the retransmission)
    private void sendAck(ForkRequest request, long clock) {
        sender.execute(() -> {
            String url = philosopherClient.getPeers().get(Long.valueOf(request.philosopherId()));
            if (url == null) {
                return;
            }
            try {
                distributedClient.sendAck(url, new AckMessage(request, philosopher.getId(), clock));
            } catch (RestClientException e) {
                System.out.println("Ack not delivered to philosopher " + request.philosopherId());
            }
        });
    }
}
