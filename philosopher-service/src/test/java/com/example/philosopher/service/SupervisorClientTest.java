package com.example.philosopher.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.time.Duration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

// Resilience tests (part 4): the supervisor is replaced by a fake server
@DisplayName("Supervisor Client Resilience Tests")
public class SupervisorClientTest {
    private static final String SUPERVISOR = "http://supervisor";

    private MockRestServiceServer fakeSupervisor;
    private SupervisorClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        fakeSupervisor = MockRestServiceServer.bindTo(builder).build();
        client = new SupervisorClient(builder, SUPERVISOR, 5);
    }

    @Test
    void testTakeForksWhenRefusedThenGiven() {
        // forks busy (false) twice, then given
        fakeSupervisor.expect(ExpectedCount.times(2), requestTo(SUPERVISOR + "/forks/take-both/2"))
            .andRespond(withSuccess("false", MediaType.APPLICATION_JSON));
        fakeSupervisor.expect(requestTo(SUPERVISOR + "/forks/take-both/2"))
            .andRespond(withSuccess("true", MediaType.APPLICATION_JSON));

        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> client.takeForks(2));
        fakeSupervisor.verify();
    }

    @Test
    void testTakeForksWhileSupervisorRestarts() {
        // the supervisor crashes, the connection is refused, then it is back
        fakeSupervisor.expect(requestTo(SUPERVISOR + "/forks/take-both/2")).andRespond(withServerError());
        fakeSupervisor.expect(requestTo(SUPERVISOR + "/forks/take-both/2")).andRespond(request -> {
            throw new IOException("Connection refused");
        });
        fakeSupervisor.expect(requestTo(SUPERVISOR + "/forks/take-both/2"))
            .andRespond(withSuccess("true", MediaType.APPLICATION_JSON));

        // the philosopher keeps trying instead of crashing
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> client.takeForks(2));
        fakeSupervisor.verify();
    }

    @Test
    void testReleaseWhenSupervisorDown() {
        fakeSupervisor.expect(requestTo(SUPERVISOR + "/forks/release-both/2")).andExpect(method(HttpMethod.POST))
            .andRespond(withServerError());

        // an exception here would kill the philosopher loop
        assertDoesNotThrow(() -> client.releaseForks(2));
    }
}
