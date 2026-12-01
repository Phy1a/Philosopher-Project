package com.example.monitor.services;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.example.monitor.models.PhilosopherEvent;
import com.example.monitor.models.PhilosopherEventType;

@DisplayName("Philosopher Event Store Tests")
public class PhilosopherEventStoreTest {
    private PhilosopherEventStore eventStore;

    @BeforeEach
    void setUp() {
        eventStore = new PhilosopherEventStore();
    }

    @Test
    void testHistorySortedByClock(){
        // Events arrive out of order, like it can happen over HTTP
        eventStore.addEvent(new PhilosopherEvent(1, PhilosopherEventType.DONE, 3));
        eventStore.addEvent(new PhilosopherEvent(1, PhilosopherEventType.HUNGRY, 1));
        eventStore.addEvent(new PhilosopherEvent(1, PhilosopherEventType.EATING, 2));

        List<PhilosopherEvent> history = eventStore.getHistory();
        assertEquals(PhilosopherEventType.HUNGRY, history.get(0).type(), "The smallest clock should come first");
        assertEquals(PhilosopherEventType.EATING, history.get(1).type());
        assertEquals(PhilosopherEventType.DONE, history.get(2).type());
    }

    @Test
    void testSameClockSortedById(){
        eventStore.addEvent(new PhilosopherEvent(2, PhilosopherEventType.HUNGRY, 1));
        eventStore.addEvent(new PhilosopherEvent(1, PhilosopherEventType.HUNGRY, 1));

        assertEquals(1, eventStore.getHistory().get(0).id(), "With equal clocks, the smallest id should come first");
    }

    @Test
    void testCurrentStateUsesHighestClock(){
        // EATING (clock 2) arrives after DONE (clock 3): the current state must still be DONE
        eventStore.addEvent(new PhilosopherEvent(1, PhilosopherEventType.DONE, 3));
        eventStore.addEvent(new PhilosopherEvent(1, PhilosopherEventType.EATING, 2));
        eventStore.addEvent(new PhilosopherEvent(2, PhilosopherEventType.HUNGRY, 1));

        Map<Long, PhilosopherEvent> states = eventStore.getCurrentStates();
        assertEquals(2, states.size(), "There should be one state per philosopher");
        assertEquals(PhilosopherEventType.DONE, states.get(1L).type(), "The event with the highest clock should win");
        assertEquals(PhilosopherEventType.HUNGRY, states.get(2L).type());
    }

    @Test
    void testConcurrentAdds() throws InterruptedException{
        Runnable addMany = () -> {
            for (int i = 0; i < 1000; i++) {
                eventStore.addEvent(new PhilosopherEvent(1, PhilosopherEventType.HUNGRY, i));
            }
        };
        Thread thread1 = new Thread(addMany);
        Thread thread2 = new Thread(addMany);

        thread1.start();
        thread2.start();
        thread1.join();
        thread2.join();

        // Without synchronized, some adds would be lost
        assertEquals(2000, eventStore.getHistory().size(), "No event should be lost");
    }
}
