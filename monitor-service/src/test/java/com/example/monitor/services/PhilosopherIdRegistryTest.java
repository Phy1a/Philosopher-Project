package com.example.monitor.services;



import java.util.NavigableSet;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentSkipListSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;


@DisplayName("Philosopher ID Registry Tests")
public class PhilosopherIdRegistryTest {
    private PhilosopherIdRegistry philosopherIdRegistry;

    
    @BeforeEach
    void setUp() {
        System.out.println("----- New test -----\n\n");
        philosopherIdRegistry = new PhilosopherIdRegistry();
    }

    @Test
    void testManyIdRegistration(){
        NavigableSet<Integer> idSet = new TreeSet<>();
        for (int i = 0; i < 10; i++) {
            Integer nextId =  philosopherIdRegistry.getNextId();
            idSet.add(nextId);
        }
        assertEquals(true, (idSet.size() == 10), "The 10 new ids shoud all be unique");
    }


    @Test
    void testFreeValidId(){
        NavigableSet<Integer> idSet = new TreeSet<>();
        Integer nextId;
        for (int i = 0; i < 5; i++) {
        nextId =  philosopherIdRegistry.getNextId();
        idSet.add(nextId);
        }
        for (Integer id : idSet) {
            assertEquals(true, philosopherIdRegistry.freeId(id),"The valid id should be allowed to be freed.");
        }
    }

    @Test
    void testFreeInvalidId(){
        
        assertEquals(false, philosopherIdRegistry.freeId(1),"The idSet is empty. \n The invalid id '1'should not be allowed to be freed.");
        
        for (int i = 0; i < 2; i++) {
        philosopherIdRegistry.getNextId();
        }

        assertEquals(false, philosopherIdRegistry.freeId(3),"The idSet constains 1 and 2.\n The invalid id '3' should not be allowed to be freed.");
    }

    @Test
    void testFreeIdTwice(){
        Integer id =  philosopherIdRegistry.getNextId();
        philosopherIdRegistry.freeId(id);
        assertEquals(false, philosopherIdRegistry.freeId(id),"The id should not be allowed to be freed twice.");

    }

    @Test
    void testReuseFreedId(){
        for (int i = 0; i < 5; i++) {
            philosopherIdRegistry.getNextId();
        }

        // The set contains 1 to 5
        philosopherIdRegistry.freeId(2);
        philosopherIdRegistry.freeId(4);

        assertEquals(2, philosopherIdRegistry.getNextId(), "The next id shoud be the lower possible");
    }

    @Test
    void testMultipleIdDemand() throws InterruptedException{
        // This set is suitable for concurrent acces in different threads
        NavigableSet<Integer> idSet = new ConcurrentSkipListSet<>();
        Thread thread1 = new Thread(() -> {
        for (int i = 0; i < 10; i++) {
                    idSet.add(philosopherIdRegistry.getNextId());
                }
            });

        Thread thread2 = new Thread(() -> {
        for (int i = 0; i < 10; i++) {
                    idSet.add(philosopherIdRegistry.getNextId());
                }
            });

        thread1.start();
        thread2.start();

        //Wait for the threads to end
        thread1.join();
        thread2.join();

        assertEquals(true, (idSet.size() == 20), "The 20 new ids shoud all be unique");
    }


}
