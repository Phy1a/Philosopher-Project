package com.example.philosopher.distributed.models;

import java.util.ArrayList;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Philosopher Fork Request Priority Tests")
public class TestForkRequest {


    @Test
    void testTimestampPriority(){
        ForkRequest x = new ForkRequest(2L, 4L);
        ForkRequest y = new ForkRequest(1L, 5L);
        assertTrue( x.compareTo(y) <  0, "X should be the priority since its clock is lower");

    }
 
    @Test
    void testIdPriority(){
        ForkRequest x = new ForkRequest(2L, 5L);
        ForkRequest y = new ForkRequest(1L, 5L);
        assertTrue(x.compareTo(y) >  0, "Y should be the priority since its clock is the same and its philosopher id is lower");
    }

    @Test
    void testEqualRequests(){
        ForkRequest x = new ForkRequest(2L, 4L);
        ForkRequest y = new ForkRequest(2L, 4L);
        assertEquals(0, x.compareTo(y), "These demands should be equals");
    }

    @Test 
    void testTreeSetOrdering(){

        TreeSet<ForkRequest> tree = new TreeSet<>();
        ForkRequest x = new ForkRequest(2L, 4L);
        ForkRequest y = new ForkRequest(1L, 4L);
        ForkRequest z = new ForkRequest(1L, 5L);

        tree.add(x);
        tree.add(y);
        tree.add(z);

        ArrayList<ForkRequest> ordered = new ArrayList<>(tree);
        assertEquals(y, ordered.get(0));
        assertEquals(x, ordered.get(1));
        assertEquals(z, ordered.get(2));
    }

    @Test
    void testTreeSetDuplicates(){
        TreeSet<ForkRequest> tree = new TreeSet<>();
        ForkRequest x = new ForkRequest(2L, 4L);
        ForkRequest y = new ForkRequest(2L, 4L);

        tree.add(x);
        tree.add(y);

        assertEquals(1, tree.size());
        assertEquals(y, tree.getFirst());
    }
}
