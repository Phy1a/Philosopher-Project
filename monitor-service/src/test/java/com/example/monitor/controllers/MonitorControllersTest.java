package com.example.monitor.controllers;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.example.monitor.services.PeerRegistry;
import com.example.monitor.services.PhilosopherEventStore;
import com.example.monitor.services.PhilosopherIdRegistry;

// Integration tests (part 4): real HTTP requests are simulated with MockMvc,
// so the controllers, the JSON conversion and the services are tested together
@DisplayName("Monitor Controllers Integration Tests")
public class MonitorControllersTest {
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        PhilosopherEventStore eventStore = new PhilosopherEventStore();
        mockMvc = MockMvcBuilders.standaloneSetup(
            new PhilosopherIdController(new PhilosopherIdRegistry(), eventStore),
            new DashboardController(eventStore),
            new PeerController(new PeerRegistry())
        ).build();
    }

    @Test
    void testNewIdsAreDifferent() throws Exception {
        mockMvc.perform(post("/get-new-philosopher-id"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$").value(1));
        mockMvc.perform(post("/get-new-philosopher-id"))
            .andExpect(jsonPath("$").value(2));
    }

    @Test
    void testEventsHistorySortedByClock() throws Exception {
        // events sent out of order, like it can happen over the network
        postEvent(1, "EATING", 3);
        postEvent(1, "HUNGRY", 2);

        mockMvc.perform(get("/events"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].type").value("HUNGRY"))
            .andExpect(jsonPath("$[1].type").value("EATING"));
    }

    @Test
    void testDashboardShowsLastState() throws Exception {
        postEvent(1, "DONE", 4);
        postEvent(1, "EATING", 3);    // late message, must not replace DONE
        postEvent(2, "HUNGRY", 2);

        mockMvc.perform(get("/philosophers"))
            .andExpect(jsonPath("$.1.type").value("DONE"))
            .andExpect(jsonPath("$.2.type").value("HUNGRY"));
    }

    @Test
    void testInvalidEventIsRefused() throws Exception {
        // an unknown event type must be rejected and not stored
        mockMvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":1,\"type\":\"SLEEPING\",\"clock\":1}"))
            .andExpect(status().isBadRequest());

        mockMvc.perform(get("/events"))
            .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void testPeerDirectory() throws Exception {
        mockMvc.perform(post("/peers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":1,\"url\":\"http://localhost:8080\"}"))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/peers"))
            .andExpect(jsonPath("$.1").value("http://localhost:8080"));
    }

    private void postEvent(long id, String type, long clock) throws Exception {
        mockMvc.perform(post("/events").contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\":" + id + ",\"type\":\"" + type + "\",\"clock\":" + clock + "}"))
            .andExpect(status().isNoContent());
    }
}
