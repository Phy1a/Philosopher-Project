package com.example.philosopher.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.example.philosopher.PhilosopherEvent;
import com.example.philosopher.PhilosopherEventType;

// Resilience tests (part 4): the monitor is replaced by a fake server
// that we can make slow, broken or unreachable
@DisplayName("Philosopher Client Resilience Tests")
public class PhilosopherClientTest {
    private static final String MONITOR = "http://monitor";

    private MockRestServiceServer fakeMonitor;
    private PhilosopherClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        fakeMonitor = MockRestServiceServer.bindTo(builder).build();
        client = new PhilosopherClient(builder, MONITOR);
    }

    @Test
    void testRequestIdRetriesUntilMonitorAnswers() {
        // the monitor fails twice (not started yet), then answers
        fakeMonitor.expect(requestTo(MONITOR + "/get-new-philosopher-id")).andRespond(withServerError());
        fakeMonitor.expect(requestTo(MONITOR + "/get-new-philosopher-id")).andRespond(withServerError());
        fakeMonitor.expect(requestTo(MONITOR + "/get-new-philosopher-id"))
            .andRespond(withSuccess("3", MediaType.APPLICATION_JSON));

        assertEquals(3, client.requestNewId(), "The philosopher should get its id once the monitor is up");
        fakeMonitor.verify();
    }

    @Test
    void testEventLostWhenMonitorDown() {
        fakeMonitor.expect(requestTo(MONITOR + "/events")).andExpect(method(HttpMethod.POST))
            .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));

        // if this threw an exception, the philosopher loop thread would die
        assertDoesNotThrow(() -> client.handleEvent(new PhilosopherEvent(1, PhilosopherEventType.HUNGRY, 1)));
    }

    @Test
    void testEventLostWhenConnectionCut() {
        // network failure: no HTTP answer at all
        fakeMonitor.expect(requestTo(MONITOR + "/events")).andRespond(request -> {
            throw new IOException("Connection refused");
        });

        assertDoesNotThrow(() -> client.handleEvent(new PhilosopherEvent(1, PhilosopherEventType.EATING, 2)));
    }

    @Test
    void testPeersEmptyWhenMonitorDown() {
        fakeMonitor.expect(requestTo(MONITOR + "/peers")).andRespond(withServerError());

        assertTrue(client.getPeers().isEmpty(), "Without the monitor, no peer is known");
    }

    @Test
    void testPeersReceived() {
        fakeMonitor.expect(requestTo(MONITOR + "/peers"))
            .andRespond(withSuccess("{\"1\":\"http://localhost:8080\",\"2\":\"http://localhost:8082\"}", MediaType.APPLICATION_JSON));

        assertEquals("http://localhost:8082", client.getPeers().get(2L));
    }
}
