package com.example.monitor.services;

import java.util.NavigableSet;
import java.util.TreeSet;

import org.springframework.stereotype.Service;

// Indicate to Spring Boot that this class is a component of the app that it must manage
// By default, it uses a singleton
@Service
public class PhilosopherIdRegistry {
    private NavigableSet<Integer> usedIdSet;

    // The list containing the next possible id value to attribute
    private NavigableSet<Integer> nextIdSet;

    // the first id to attribute
    private Integer counter = 1;

    public PhilosopherIdRegistry(){
         usedIdSet = new TreeSet<>();
         nextIdSet = new TreeSet<>();
    }

    // Return the next id to attribute to a new philosopher
    public synchronized Integer getNextId(){

        Integer nextId;

        // if not freed id is available
        if (nextIdSet.isEmpty()){
            nextId = counter;
            counter ++;
        }
        else{
            // pop the smallest element of the set and return it
            nextId = nextIdSet.pollFirst();
        }

        usedIdSet.add(nextId);
        return nextId;
    }

    // This function free the specified id
    // Return true if the id was valid, false otherwise
    public synchronized boolean freeId(Integer id){
        // if the element is in the idList ; remove it
        if (usedIdSet.remove(id)){
            // and added the available id Set
            nextIdSet.add(id);
            return true;
        }
        else{
            return false;
        }
    }

    public boolean idIdUsed(Integer id){
        return (usedIdSet.contains(id));
    }

}
