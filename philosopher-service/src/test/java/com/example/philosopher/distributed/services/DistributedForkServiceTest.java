package com.example.philosopher.distributed.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import com.example.philosopher.Philosopher;
import com.example.philosopher.distributed.clients.DistributedClient;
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

    @Mock
    private DistributedClient distributedClient;

    @Mock
    private PhilosopherClient philosopherClient;

    private DistributedForkRegistry registry;
    private Philosopher philosopher;
    private DistributedForkService service;

    @BeforeEach
    void setUp() {
        lenient().when(philosopherClient.getPeers()).thenReturn(Map.of(
            1L, URL_1,
            2L, "http://localhost:8082",
            3L, "http://localhost:8083"));

        registry = new DistributedForkRegistry();
        philosopher = new Philosopher(Philosopher.State.THINKING);
        philosopher.setId(2);
        service = new DistributedForkService(registry, distributedClient, philosopherClient, 5);
        service.initialize(philosopher);
    }

    @Test
    void testGiveTokenToRequester(){
        // philosopher 1 uses forks 1 and 2, we do not need fork 2 right now
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 5L), 5L));

        ArgumentCaptor<TokenMessage> sent = ArgumentCaptor.forClass(TokenMessage.class);
        verify(distributedClient).sendToken(eq(URL_1), sent.capture());
        assertEquals(new ForkToken(2), sent.getValue().token());
        assertEquals(0, registry.getTokensCount(), "The token should have left");
    }

    @Test
    void testKeepTokenNotNeeded(){
        // philosopher 4 uses forks 4 and 5, not our fork 2
        service.receiveRequest(new RequestMessage(new ForkRequest(4, 5L), 5L));

        verify(distributedClient, never()).sendToken(any(), any());
        assertEquals(1, registry.getTokensCount());
    }

    @Test
    void testKeepTokenForOlderOwnRequest(){
        // our request (clock 3) is older than the one of philosopher 1 (clock 5)
        registry.addRequest(new ForkRequest(2, 3L));
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 5L), 5L));

        verify(distributedClient, never()).sendToken(any(), any());
    }

    @Test
    void testGiveTokenToOlderRequest(){
        // our request (clock 8) is newer: philosopher 1 has the priority
        registry.addRequest(new ForkRequest(2, 8L));
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 5L), 5L));

        verify(distributedClient).sendToken(eq(URL_1), any());
    }

    @Test
    void testSameClockSmallestIdWins(){
        registry.addRequest(new ForkRequest(2, 5L));
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 5L), 5L));

        verify(distributedClient).sendToken(eq(URL_1), any());
    }

    @Test
    void testTokenKeptWhenSendFails(){
        // philosopher 1 is unreachable: the token must not be lost
        doThrow(new RestClientException("down")).when(distributedClient).sendToken(any(), any());
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 5L), 5L));

        assertTrue(registry.getTokens().contains(new ForkToken(2)));
    }

    @Test
    void testAckAndLamportClock(){
        service.receiveRequest(new RequestMessage(new ForkRequest(1, 10L), 10L));

        verify(distributedClient).sendAck(eq(URL_1), any());
        assertTrue(philosopher.getClock() > 10, "The clock should jump after the received clock");
    }

    @Test
    void testDoneRemovesRequest(){
        // philosopher 1 has eaten: his old request must not attract our token anymore
        registry.addRequest(new ForkRequest(1, 2L));
        registry.addRequest(new ForkRequest(2, 5L));
        service.receiveDone(new DoneMessage(new ForkRequest(1, 2L), 6L));

        verify(distributedClient, never()).sendToken(any(), any());
        assertEquals(List.of(new ForkRequest(2, 5L)), registry.getRequests());
    }
}
