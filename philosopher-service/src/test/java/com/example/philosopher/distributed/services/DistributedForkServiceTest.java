package com.example.philosopher.distributed.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import com.example.philosopher.Philosopher;
import com.example.philosopher.distributed.clients.DistributedClient;
import com.example.philosopher.distributed.models.AckMessage;
import com.example.philosopher.distributed.models.DoneMessage;
import com.example.philosopher.distributed.models.ForkRequest;
import com.example.philosopher.distributed.models.ForkToken;
import com.example.philosopher.distributed.models.RequestMessage;
import com.example.philosopher.distributed.models.TokenMessage;
import com.example.philosopher.service.PhilosopherClient;

// The HTTP clients are replaced by Mockito mocks: we only test the decisions of the protocol.
// We are philosopher 2 (forks 2 and 3) and we start with the token of fork 2.
@ExtendWith(MockitoExtension.class)
@DisplayName("Distributed Fork Service Tests")
public class DistributedForkServiceTest {
    private static final String URL_1 = "http://localhost:8081";
    private static final String URL_3 = "http://localhost:8083";

    @Mock
    private DistributedClient distributedClient;

    @Mock
    private PhilosopherClient philosopherClient;

    private ScheduledExecutorService sender;
    private DistributedForkRegistry registry;
    private Philosopher philosopher;
    private DistributedForkService service;

    @BeforeEach
    void setUp() {
        lenient().when(philosopherClient.getPeers()).thenReturn(Map.of(
            1L, URL_1,
            2L, "http://localhost:8082",
            3L, URL_3));

        sender = Executors.newSingleThreadScheduledExecutor();
        registry = new DistributedForkRegistry();
        philosopher = new Philosopher(Philosopher.State.THINKING);
        philosopher.setId(2);
        // short retry delay so the retransmission tests stay fast
        service = new DistributedForkService(registry, distributedClient, philosopherClient, 5, 300, sender);
        service.initialize(philosopher);
    }

    @AfterEach
    void tearDown() {
        sender.shutdownNow();
    }

    // the messages leave through one thread: waiting for an empty task means all the previous ones are done
    private void waitSent() throws Exception {
        sender.submit(() -> {}).get();
    }

    @Test
    void testGiveTokenToRequester() throws Exception{
        // philosopher 1 uses forks 1 and 2, we do not need fork 2 right now
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 5L), 5L));
        waitSent();

        ArgumentCaptor<TokenMessage> sent = ArgumentCaptor.forClass(TokenMessage.class);
        verify(distributedClient).sendToken(eq(URL_1), sent.capture());
        assertEquals(new ForkToken(2), sent.getValue().token());
        assertEquals(0, registry.getTokensCount(), "The token should have left");
    }

    @Test
    void testKeepTokenNotNeeded() throws Exception{
        // philosopher 4 uses forks 4 and 5, not our fork 2
        service.receiveRequest(new RequestMessage(new ForkRequest(4, 5L), 5L));
        waitSent();

        verify(distributedClient, never()).sendToken(any(), any());
        assertEquals(1, registry.getTokensCount());
    }

    @Test
    void testKeepTokenForOlderOwnRequest() throws Exception{
        // our request (clock 3) is older than the one of philosopher 1 (clock 5)
        registry.addRequest(new ForkRequest(2, 3L));
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 5L), 5L));
        waitSent();

        verify(distributedClient, never()).sendToken(any(), any());
    }

    @Test
    void testGiveTokenToOlderRequest() throws Exception{
        // our request (clock 8) is newer: philosopher 1 has the priority
        registry.addRequest(new ForkRequest(2, 8L));
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 5L), 5L));
        waitSent();

        verify(distributedClient).sendToken(eq(URL_1), any());
    }

    @Test
    void testSameClockSmallestIdWins() throws Exception{
        registry.addRequest(new ForkRequest(2, 5L));
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 5L), 5L));
        waitSent();

        verify(distributedClient).sendToken(eq(URL_1), any());
    }

    @Test
    void testTokenKeptWhenSendFails() throws Exception{
        // philosopher 1 is unreachable: the token must not be lost
        doThrow(new RestClientException("down")).when(distributedClient).sendToken(any(), any());
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 5L), 5L));
        waitSent();

        assertTrue(registry.getTokens().contains(new ForkToken(2)));
    }

    @Test
    void testAckAndLamportClock() throws Exception{
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 10L), 10L));
        waitSent();

        verify(distributedClient).sendAck(eq(URL_1), any());
        assertTrue(philosopher.getClock() > 10, "The clock should jump after the received clock");
    }

    @Test
    void testNewRequestReplacesOldOne() throws Exception{
        // the DONE of the old request of philosopher 4 was lost
        registry.addRequest(new ForkRequest(4, 2L));
        service.receiveRequest(new RequestMessage(new ForkRequest(4, 9L), 9L));

        assertEquals(List.of(new ForkRequest(4, 9L)), registry.getRequests());
    }

    @Test
    void testTakeForksWithBothTokens() throws Exception{
        registry.addToken(new ForkToken(3));
        service.takeForks(2);
        waitSent();

        // the request is sent to everybody except ourselves
        verify(distributedClient).sendRequest(eq(URL_1), any());
        verify(distributedClient).sendRequest(eq(URL_3), any());
        verify(distributedClient, never()).sendRequest(eq("http://localhost:8082"), any());
    }

    @Test
    void testTakeForksWaitsForMissingToken() throws InterruptedException{
        Thread hungry = startHungryThread();
        hungry.join(500);
        assertTrue(hungry.isAlive(), "Without the token of fork 3 the philosopher must wait");

        service.receiveToken(new TokenMessage(new ForkToken(3), ownRequest(), 3, 20L));
        hungry.join(1000);
        assertFalse(hungry.isAlive(), "With both tokens the philosopher can eat");
    }

    @Test
    void testRetransmissionOnlyToMissingAcks() throws InterruptedException{
        Thread hungry = startHungryThread();

        // philosopher 1 answers quickly, philosopher 3 never answers
        ForkRequest request = waitOwnRequest();
        service.receiveAck(new AckMessage(request, 1, 5L));

        verify(distributedClient, timeout(2000).atLeast(3)).sendRequest(eq(URL_3), any());
        verify(distributedClient, times(1)).sendRequest(eq(URL_1), any());
        hungry.interrupt();
    }

    @Test
    void testEatingKeepsTokensThenReleaseGivesThem() throws Exception{
        registry.addToken(new ForkToken(3));
        service.takeForks(2);

        // philosopher 1 asks with an older clock, but we are eating: we keep fork 2
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 0L), 0L));
        waitSent();
        verify(distributedClient, never()).sendToken(any(), any());

        // after the meal, fork 2 goes to philosopher 1, and he learns we are done BEFORE getting it
        service.releaseForks(2);
        waitSent();
        InOrder order = inOrder(distributedClient);
        order.verify(distributedClient).sendDone(eq(URL_1), any());
        ArgumentCaptor<TokenMessage> sent = ArgumentCaptor.forClass(TokenMessage.class);
        order.verify(distributedClient).sendToken(eq(URL_1), sent.capture());
        assertEquals(new ForkToken(2), sent.getValue().token());
        verify(distributedClient).sendDone(eq(URL_3), any());
    }

    @Test
    void testReceivedTokenForwardedToOlderRequest() throws Exception{
        // philosopher 3 (forks 3 and 4) is waiting, we do not want fork 3
        registry.addRequest(new ForkRequest(3, 1L));
        service.receiveToken(new TokenMessage(new ForkToken(3), new ForkRequest(3, 1L), 4, 5L));
        waitSent();

        verify(distributedClient).sendToken(eq(URL_3), any());
        assertFalse(registry.getTokens().contains(new ForkToken(3)));
    }

    @Test
    void testDoneRemovesRequest() throws Exception{
        // philosopher 1 has eaten: his old request must not attract our token anymore
        registry.addRequest(new ForkRequest(1, 2L));
        registry.addRequest(new ForkRequest(2, 5L));
        service.receiveDone(new DoneMessage(new ForkRequest(1, 2L), 6L));
        waitSent();

        verify(distributedClient, never()).sendToken(any(), any());
        assertEquals(List.of(new ForkRequest(2, 5L)), registry.getRequests());
    }

    private Thread startHungryThread() {
        Thread hungry = new Thread(() -> {
            try {
                service.takeForks(2);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        hungry.start();
        return hungry;
    }

    private ForkRequest ownRequest() {
        for (ForkRequest request : registry.getRequests()) {
            if (request.philosopherId() == 2) {
                return request;
            }
        }
        return null;
    }

    private ForkRequest waitOwnRequest() throws InterruptedException {
        while (ownRequest() == null) {
            Thread.sleep(10);
        }
        return ownRequest();
    }
}
